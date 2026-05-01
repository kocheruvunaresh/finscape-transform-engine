package com.finscape.jsontransformer.service;

import java.io.File;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.json.XML;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.GsonJsonProvider;
import com.finscape.jsontransformer.freemarker.JsonUtil;
import com.finscape.jsontransformer.freemarker.TemplateManager;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.jsontransformer.util.HMACEncryption;
import com.finscape.jsontransformer.util.RSAEncryption;
import com.finscape.jsontransformer.util.SHA256Encryption;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.FieldList;
import com.finscape.commonlib.utils.AESEncryption;

import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.template.Configuration;
import freemarker.template.TemplateHashModel;
import lombok.extern.log4j.Log4j2;

@Service
@Log4j2
public class Json2JsonService extends APIManagerService {

	static Logger logger = LoggerFactory.getLogger(Json2JsonService.class);

	private static final com.jayway.jsonpath.Configuration jPathConfiguration = com.jayway.jsonpath.Configuration
			.builder().jsonProvider(new GsonJsonProvider())/* .mappingProvider(new JacksonMappingProvider()) */
			.build();

	@Value("${templateFilePath}")
	private String templateFilePath;

	@Autowired
	private DestinationService destinationService;

	@Autowired
	private HMACEncryption hmacEncryption;

	@Autowired
	private RSAEncryption rsaEncryption;

	@Autowired
	private SHA256Encryption sha256Encryption;

	@Autowired
	private CommonUtil commonUtil;

	public ResponseEntity<String> executeV2(String payload, ServiceDefinitionDTO definition, AuditTrail audit, String isXMLInputFlag) {
        logger.info("in executeV2 method ");

        ResponseEntity< String > responseEntity = null;
        long start = System.nanoTime();
        String serviceName = definition.getServiceName();
        String operationName = definition.getAppOperationName();
        String version = String.valueOf( definition.getVersion() );
    	TemplateManager templateManager = new TemplateManager();
        try
        {
            String path = templateFilePath+ File.separator + serviceName + "_" + version + File.separator + operationName;
        	logger.info("templateFilePath = {} ", path);
            templateManager.setTemplateDirectory( path );
            
            String ftlFileName = definition.getDestinationRequestFileName();
            if((ftlFileName != null && ftlFileName.length()>0 ) || (definition.getManualMapping()!=null && definition.getManualMapping()))
            {
                if( payload != null )
                {
                    String destinationRequest = applyFtl( payload, ftlFileName, templateManager, definition );
                    System.out.println("Before update destinationRequest == "+destinationRequest);
                    
					destinationRequest = updateFieldDataRequest(definition.getPrePostSetdata(), commonUtil.convertPayloadAsJSONObject( destinationRequest), "REQUEST");
					destinationRequest = updateFieldEncryption(definition.getPrePostSetdata(), commonUtil.convertPayloadAsJSONObject( destinationRequest), "REQUEST");
                    audit.setDestinationRequest(maskRequestIntoAudit(definition.getPrePostSetdata(), commonUtil.convertPayloadAsJSONObject( destinationRequest), "REQUEST"));
                    audit.setDestinationRequestDate( new Date() );

					JsonObject fullPayload = commonUtil.convertPayloadAsJSONObject(payload);
                    
                    if( destinationRequest != null )
                    {
                    	JsonObject destinationRequestJson = commonUtil.convertPayloadAsJSONObject( destinationRequest );
                        if( destinationRequestJson != null )
                        {
                        	logger.info("destinationRequestJson -- {}", destinationRequestJson);

                        	if("Y".endsWith(isXMLInputFlag)) {
                        		fullPayload = destinationRequestJson;
                        	}
                            ResponseEntity< String > resEntity = destinationService.execute( destinationRequestJson, definition, null, audit, fullPayload );
                            
                            if( resEntity != null )
                            {
                                String responseBody = resEntity.getBody();
                                if (resEntity.getBody() != null) {
    								log.info("Response is : " + resEntity.getBody().toString());
    								audit.setDestinationResponse(resEntity.getBody().toString());
    							}
                                 
                                if( responseBody != null && !responseBody.isEmpty() && resEntity.getStatusCode()!=HttpStatus.INTERNAL_SERVER_ERROR)
                                {
                                    //Convert destination response body to source response
                                    String responseFtlFileName = definition.getSourceResponseFileName();
                                    String sourceResponse=responseBody;
                                    if( (responseFtlFileName!=null && responseFtlFileName.length()>0 ) || (definition.getManualMapping()!=null && definition.getManualMapping())) {
                                        sourceResponse = applyFtlResponse(responseBody, responseFtlFileName, templateManager, definition, resEntity.getStatusCodeValue() );
                                    }

                                    if(sourceResponse !=null && sourceResponse.length()>0 && definition.getPrePostSetdata()!=null && definition.getPrePostSetdata().length() > 0 ) {
                                        
                                    	try {
	                                    	sourceResponse = updateFieldDataRequest( definition.getPrePostSetdata(), new Gson().fromJson(sourceResponse.toString(), JsonObject.class), "RESPONSE" );
	                                        //sourceResponse = updateFieldEncryption( definition.getPrePostSetdata(), (JSONObject) jsonParser.parse(sourceResponse.toString()), "RESPONSE" );
                                    	
                                    	} catch (Exception e) {
                    					}
                                    }
                                    
                                    if( sourceResponse != null )
                                    {
                                        responseEntity = new ResponseEntity<>( sourceResponse, resEntity.getHeaders(), resEntity.getStatusCode());
                                    }
                                }
                                else
                                {
                                    responseEntity = resEntity;//new ResponseEntity<String>( "", resEntity.getHeaders(), resEntity.getStatusCode());
                                }
                            }
                        }
                    }
                }
            }
            else
            {
            	JsonObject fullPayload = commonUtil.convertPayloadAsJSONObject(payload);
                audit.setDestinationRequestDate( new Date() );
                audit.setDestinationRequest(maskRequestIntoAudit(definition.getPrePostSetdata(), fullPayload, "REQUEST"));
			
				payload = updateFieldDataRequest(definition.getPrePostSetdata(), fullPayload, "REQUEST");
            	payload = updateFieldEncryption(definition.getPrePostSetdata(), fullPayload, "REQUEST");

                responseEntity = destinationService.execute( fullPayload, definition, null, audit, fullPayload);
                String sourceResponse=responseEntity.getBody();
                if(responseEntity.getBody()!=null ) {
         			audit.setDestinationResponse( responseEntity.getBody().toString() );
         		}
                if(definition.getSourceResponseFileName()!=null && definition.getSourceResponseFileName().length()>0) {
                    sourceResponse = applyFtl( sourceResponse, definition.getSourceResponseFileName(), templateManager );
                }
                
                if(sourceResponse !=null && sourceResponse.length()>0 && definition.getPrePostSetdata()!=null && definition.getPrePostSetdata().length() > 0 ) {
                	try {
						sourceResponse = updateFieldDataRequest( definition.getPrePostSetdata(), new Gson().fromJson(sourceResponse.toString(), JsonObject.class) , "RESPONSE" );
					} catch (Exception e) {
					}
                }
             	responseEntity = new ResponseEntity<>( sourceResponse, responseEntity.getHeaders(), responseEntity.getStatusCode());
            }
        }
        catch ( Exception e )
        {
            e.printStackTrace();
            String erroMessage = String.valueOf(e.getMessage());
            if(erroMessage.contains("400")) {
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.BAD_REQUEST);
            } else if(erroMessage.contains("401")) {
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.UNAUTHORIZED);
            } else if(erroMessage.contains("403")) {
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.FORBIDDEN);
            } else if(erroMessage.contains("404")) {
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.NOT_FOUND);
            } else if(erroMessage.contains("409")) {
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.CONFLICT);
            } else if(erroMessage.contains("502")) {
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.BAD_GATEWAY);
            } else if(erroMessage.contains("503")) {
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.SERVICE_UNAVAILABLE);
            } else if(erroMessage.contains("504")) {
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.GATEWAY_TIMEOUT);
            } else if (e instanceof HttpStatusCodeException) {
                logger.error(((HttpStatusCodeException) e ).getResponseBodyAsString());
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + ((HttpStatusCodeException) e).getResponseBodyAsString() + "}", HttpStatus.INTERNAL_SERVER_ERROR);
            } else {
                logger.error( e.getMessage());
                return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + e.getMessage()+ "}", HttpStatus.BAD_REQUEST);
            }
        }
        
        audit.setDestinationResponseDate( new Date() );
        audit.setBackendResponseCode( responseEntity.getStatusCodeValue() );
        
        long end = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        logger.info( "Execution took {} ms", apiTime );
        
        return responseEntity;
    } 
	
	/**
	 * Method to replace the data in response json from xml
	 * 
	 * @param destReq
	 * @param fullPayload
	 * @param jsonObject
	 * @return
	 */
	public JsonObject replaceRequestDataByMapping(JsonObject destReq, JsonObject fullPayload,
			JsonObject mappingObj, int statusCode) {
		// get list of paths available on the json from file data
		List<String> pathList = commonUtil.getJsonPathsFromJson(fullPayload.toString());
		DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(destReq);
		Map<String, Map<String, Object>> pathKeyMap = new HashMap<>();
		for (String destPathKey : pathList) {
			// create path for finding the value in mapping json
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", destPathKey);
			net.minidev.json.JSONArray mappedJson = JsonPath.read(mappingObj.toString(), mappedJsonQuery);
			if (!mappedJson.isEmpty()) {
				org.json.JSONObject mappedJsonObj = new org.json.JSONObject(new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
				Object destMappedPathkey = JsonPath.read(mappedJsonObj.toString(), "$.path");
				Object payloadMappedPathKey = null;
				try {
					payloadMappedPathKey = JsonPath.read(mappedJsonObj.toString(), "$.mapping.path");
				} catch (Exception e) {
					payloadMappedPathKey = JsonPath.read(mappedJsonObj.toString(), "$.path");
					destMappedPathkey = JsonPath.read(mappedJsonObj.toString(), "$.destPath");
				}
				
				replaceDataWithMappedKeys(destMappedPathkey, payloadMappedPathKey, mappedJson, mappingObj, fullPayload, destContext);
				Map<String, Object> detailsMap = new HashMap<>();
				detailsMap.put("payloadMappedPathKey", payloadMappedPathKey);
				detailsMap.put("mappedJson", mappedJson);
				pathKeyMap.put(destPathKey, detailsMap);
			} else {
				String similarKey = getRequestSimilarKey(pathKeyMap, destPathKey);
				if(Objects.nonNull(similarKey)) {
					mappedJson = (net.minidev.json.JSONArray) pathKeyMap.get(similarKey).get("mappedJson");
					org.json.JSONObject mappedJsonObj = new org.json.JSONObject(new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
					Object destMappedPathkey = JsonPath.read(mappedJsonObj.toString(), "$.path");
					Object payloadMappedPathKey = null;
					try {
						payloadMappedPathKey = JsonPath.read(mappedJsonObj.toString(), "$.mapping.path");
					} catch (Exception e) {
						payloadMappedPathKey = JsonPath.read(mappedJsonObj.toString(), "$.path");
						destMappedPathkey = JsonPath.read(mappedJsonObj.toString(), "$.destPath");
					}
					if(destPathKey.matches("([a-zA-Z0-9_-]+[.0-9])(.*)")) {
						payloadMappedPathKey = replaceSrcIndexes(destPathKey, payloadMappedPathKey.toString());
						destMappedPathkey = replaceSrcIndexes(destPathKey, destMappedPathkey.toString());
					}
						
					replaceDataWithMappedKeys(destMappedPathkey, payloadMappedPathKey, mappedJson, mappingObj, fullPayload, destContext);
				} 
			}
		}
		return destReq;
	}
	
	/**
	 * Method to replace the data in response json from xml
	 * 
	 * @param destReq
	 * @param fullPayload
	 * @param jsonObject
	 * @return
	 */
	public JsonObject replaceResponseDataByMapping(JsonObject respObj, JsonObject fileData,
			JsonObject mappingObj, int statusCode) {
		// get list of paths available on the json from file data
		List<String> pathList = commonUtil.getJsonPathsFromJson(fileData.toString());
		List<String> payloadPathList = commonUtil.getJsonPathsFromJson(respObj.toString());
		DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(fileData);
		Map<String, Map<String, Object>> pathKeyMap = new HashMap<>();
		for (String destPathKey : pathList) {
			// create path for finding the value in mapping json
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", destPathKey);
			net.minidev.json.JSONArray mappedJson = JsonPath.read(mappingObj.toString(), mappedJsonQuery);
			if (!mappedJson.isEmpty()) {
				org.json.JSONObject mappedJsonObj = new org.json.JSONObject(new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
				Object destMappedPathkey = JsonPath.read(mappedJsonObj.toString(), "$.path");
				Object payloadMappedPathKey = JsonPath.read(mappedJsonObj.toString(), "$.mapping.path");
				replaceDataWithMappedKeys(destMappedPathkey, payloadMappedPathKey, mappedJson, mappingObj, respObj, destContext);
				List<String> similarKeys = getResponseSimilarKey(payloadPathList, payloadMappedPathKey.toString());
				for (String similarKey : similarKeys) {
					if(!similarKey.equalsIgnoreCase(payloadMappedPathKey.toString())) {
						String destinationPathKey = replaceDestinationIndexes(destPathKey, similarKey);
						replaceResponseDataWithMappedKeys(destinationPathKey, similarKey, mappedJson, mappingObj, respObj, destContext);
					}
				}
			}
			
		}
		return fileData;
	}
	
	public void replaceDataWithMappedKeys(Object destPathkey, Object payloadPathKey, net.minidev.json.JSONArray mappedJson, JsonObject mappingObj, JsonObject fullPayload, DocumentContext destContext) {
		if (!mappedJson.isEmpty()) {
			// get the mapped json object
			try {
				// get the value to be replaced
				Object replaceValue = getPayloadPathValue(fullPayload, payloadPathKey, mappingObj, destPathkey.toString());
				JsonPath compiledPath = JsonPath.compile(
						"$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
				try {
					destContext.read(compiledPath.getPath());
					destContext.set(compiledPath, replaceValue);
				} catch (Exception e) {
					
					String arrayPath = extractStringMatches(compiledPath.getPath());
					if(Objects.nonNull(arrayPath)) {
						String keyName = destPathkey.toString().substring(destPathkey.toString().lastIndexOf(".") + 1);
						try {
							Object array = destContext.read(arrayPath);
							LinkedHashMap jObj = JsonPath.parse(array.toString()).json();
							jObj.put(keyName, replaceValue);
							destContext.set(arrayPath, jObj);
						} catch(Exception x) {
							arrayPath = extractStringMatches(compiledPath.getPath(), 1);
							JSONObject jObj = new JSONObject();
							jObj.put(keyName, replaceValue);
							Object newNode = JsonPath.parse(jObj.toJSONString()).json();
							destContext.add(arrayPath, newNode);
						}
					}
				}
				
			} catch (Exception e) {
				if (e instanceof PathNotFoundException) {
					logger.info(String.format("%1s not found for == %2s", payloadPathKey.toString(), destPathkey));
				}
				e.printStackTrace();
			}
		}
	}
	
	public void replaceDataWithEmpty(Object destPathkey, DocumentContext destContext) {
		try {
			JsonPath compiledPath = JsonPath
					.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
			try {
				destContext.read(compiledPath.getPath());
				destContext.set(compiledPath, StringUtils.EMPTY);
			} catch (Exception e) {
				destContext.add(compiledPath, StringUtils.EMPTY);
			}

		} catch (Exception e) {
			if (e instanceof PathNotFoundException) {
				logger.info(String.format("%1s not found for == %2s", destPathkey.toString(), destPathkey));
			}
			e.printStackTrace();
		}
	}
	
	public void replaceResponseDataWithMappedKeys(Object destPathkey, Object payloadPathKey, net.minidev.json.JSONArray mappedJson, JsonObject mappingObj, JsonObject fullPayload, DocumentContext destContext) {
		if (!mappedJson.isEmpty()) {
			// get the mapped json object
			try {
				// get the value to be replaced
				Object replaceValue = getPayloadPathValue(fullPayload, payloadPathKey, mappingObj, destPathkey.toString());
				
				JsonPath compiledPath = JsonPath.compile(
						"$.".concat(destPathkey.toString()).replaceAll("(\\.)(\\d+)(\\.)", "[$2]"));
				try {
					destContext.read(compiledPath.getPath());
					destContext.set(compiledPath, replaceValue);
				} catch (Exception e) {
					try {
						Object objPath = destPathkey.toString().substring(0, destPathkey.toString().lastIndexOf("."));
						String keyName = destPathkey.toString().substring(destPathkey.toString().lastIndexOf(".") + 1);
						String replacedPath = "$.".concat(objPath.toString()).replaceAll("(\\.)(\\d+)", "[$2]");
						compiledPath = JsonPath.compile(replacedPath);
						destContext.read(compiledPath.getPath());
						destContext.put(compiledPath, keyName, replaceValue);
					} catch (Exception ex) {
						if (ex instanceof PathNotFoundException) {
							logger.info(String.format("%1s not found for == %2s", payloadPathKey.toString(), destPathkey));
							String objPath = destPathkey.toString().substring(0, destPathkey.toString().lastIndexOf(".")).replaceAll("\\.\\d+", "");
							String keyName = destPathkey.toString().substring(destPathkey.toString().lastIndexOf(".") + 1);
							compiledPath = JsonPath.compile("$.".concat(objPath));
							JSONObject jObj = new JSONObject();
							jObj.put(keyName, replaceValue);
							Object newNode = JsonPath.parse(jObj.toJSONString()).json();
							destContext.add(compiledPath, newNode);
//							destContext.put(compiledPath, keyName, replaceValue);
						}
					}
				}
				
			} catch (Exception e) {
				if (e instanceof PathNotFoundException) {
					logger.info(String.format("%1s not found for == %2s", payloadPathKey.toString(), destPathkey));
				}
				e.printStackTrace();
			}
		}
	}
	
	public String replaceDestIndexes(String pathKey, String similarKey) {
        // Use regular expression to extract the number
		Pattern pattern = Pattern.compile("\\\\d+");
        Matcher matcher = pattern.matcher(similarKey);
        StringBuilder replacedString = new StringBuilder();
        int index = 0;
        while (matcher.find()) {
            String number = matcher.group();
            replacedString.append(pathKey.substring(index, matcher.start()));
            replacedString.append(number);
            index = matcher.end();
        }
        replacedString.append(pathKey.substring(index));

        System.out.println("Replaced string: " + replacedString.toString());
        return replacedString.toString();
    }
	
	public String replaceSrcIndexes(String destPathKey, String srcPathKey) {
		// Use regular expression to extract the number
		String number = extractNumber(destPathKey);
		srcPathKey = srcPathKey.replaceFirst("\\d+", number);
		return srcPathKey;
	}
	
	public String replaceDestinationIndexes(String destPathKey, String srcPathKey) {
		// Use regular expression to extract the number
		String number = extractNumber(srcPathKey);
		destPathKey = destPathKey.replaceFirst("\\d+", number);
		return destPathKey;
	}
	
	private String extractNumber(String input) {
        // Use regular expression to extract the number
        String regex = "(.*)([0-9]+)(.*)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);

        // Check if the pattern matches and extract the number
        if (matcher.matches()) {
            return matcher.group(2); // Extract the first group (the number)
        } else {
            throw new IllegalArgumentException("Input does not match expected pattern.");
        }
    }
	
	private String extractStringMatches(String input) {
		// Use regular expression to extract the number
		String regex = "(.*)(\\[\\d+\\])";
		Pattern pattern = Pattern.compile(regex);
		Matcher matcher = pattern.matcher(input);
		
		// Check if the pattern matches and extract the number
		if (matcher.find()) {
            return matcher.group(); // Extract the matched group
        }
		return null;
	}
	
	private String extractStringMatches(String input, int matchGroup) {
		// Use regular expression to extract the number
		String regex = "(.*)(\\[\\d+\\])";
		Pattern pattern = Pattern.compile(regex);
		Matcher matcher = pattern.matcher(input);
		
		// Check if the pattern matches and extract the number
		if (matcher.find()) {
			return matcher.group(matchGroup); // Extract the matched group
		}
		return null;
	}
	
	private String getRequestSimilarKey(Map<String, Map<String, Object>> pathKeyMap, String path) {
		String regex = path.replaceAll("([.0-9]+)", "\\.\\\\d+\\.");
        Pattern pattern = Pattern.compile(regex);

        // Iterate over the keys of the map
        for (String key : pathKeyMap.keySet()) {
            Matcher matcher = pattern.matcher(key);
            if (matcher.matches()) {
            	return key;
            } 
        }
        
        return null;
	}
	
	private List<String> getResponseSimilarKey(List<String> payloadPaths, String path) {
		List<String> matchedPaths = new ArrayList<>();
		String regex = path.replaceAll("([.0-9]+)", "\\.\\\\d+\\.");
        Pattern pattern = Pattern.compile(regex);
        for (String key : payloadPaths) {
            Matcher matcher = pattern.matcher(key);
            if (matcher.matches()) {
            	matchedPaths.add(key);
            } 
        }
		return matchedPaths;
	}
	
	
	private Object getPayloadPathValue(JsonObject payload, Object payloadPathKey, JsonObject mapping,
			String replacePath) {
		
		Object payloadPathValue = null;
		try {
			payloadPathValue = JsonPath.read(payload.toString(),
					"$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
		} catch (Exception e1) {
			e1.printStackTrace();
		}

		if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", replacePath);
			net.minidev.json.JSONArray mappedJson = JsonPath.read(mapping.toString(), mappedJsonQuery);
			try {
				logger.info("Obtaining default value from mapping");
				payloadPathValue = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.defaultValue");
				if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
					logger.info("Obtaining alternative value from mapping");
					try {
						Object alternativePath = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.alternativeFieldName");
						payloadPathValue = JsonPath.read(payload.toString(),
								"$.".concat(alternativePath.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
					} catch (Exception e) {
						e.printStackTrace();
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				try {
					logger.info("Obtaining alternative value from mapping");
					Object alternativePath = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.alternativeFieldName");
					payloadPathValue = JsonPath.read(payload.toString(),
							"$.".concat(alternativePath.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
				} catch (Exception e2) {
					e2.printStackTrace();
				}
			}
		}

		if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
			payloadPathValue = "";
		}

		return payloadPathValue;
	}
	
	private JsonObject replaceDataBymapping(JsonObject destReq, JsonObject payload, JsonObject mapping,
			int statusCode) {
		
		System.out.println("payload == "+payload);									
		System.out.println("destReq == "+destReq);									
		System.out.println("mapping == "+mapping);									

		if (destReq != null && payload != null && mapping != null) {
			DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(destReq);
			for (Object key : mapping.keySet()) {
				// based on you key types
				String keyStr = (String) key;
				Object keyValue = mapping.get(keyStr);
				logger.info("keyStr == "+keyStr+", keyValue == "+keyValue);

				if (keyValue instanceof JsonObject) {
					if (((JsonObject) keyValue).has("mapping")) {
						Object destPathkey = JsonPath.read(keyValue.toString(), "$.path");
						Object payloadPathKey = JsonPath.read(keyValue.toString(), "$.mapping.path");
						Object defaultValue=null;
						String pathValue =null;
						logger.info("destPathkey == "+destPathkey);
						logger.info("payloadPathKey == "+payloadPathKey);

						try {
							defaultValue = JsonPath.read(keyValue.toString(), "$.mapping.additionalDetails.defaultValue");
						} catch (Exception e1) {
							logger.error(e1.getMessage());
						}
						
						try {
							pathValue = JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
						} catch (Exception e) {
							logger.error(e.getMessage());
							
							try {
								Object alternativeFieldName = JsonPath.read(keyValue.toString(), "$.mapping.additionalDetails.alternativeFieldName");
								pathValue = alternativeFieldName.toString();
							} catch (Exception e1) {
								logger.error(e1.getMessage());
							}
						}
						
						try {
							if(pathValue!=null && pathValue.length()>0) {
								String value=JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
								destContext.set(JsonPath.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))));
								if((value == null || value.length()==0) && defaultValue!=null && defaultValue.toString().length()>0) {
									destContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), defaultValue);
								}
							} else {
								destContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), "");
								if(defaultValue!=null && defaultValue.toString().length()>0) {
									destContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), defaultValue);
								}
							}
						} catch (Exception e) {
							if(e instanceof PathNotFoundException) {
								logger.info(payloadPathKey.toString()+" not found for ==  "+destPathkey);
							}
						}
						
						// Write instructions list business logic here
						try {
							String instructionsList = JsonPath.read(keyValue.toString(), "$.mapping.instructionsList");
							String response = CommonUtil.processBusinessLogic(instructionsList, payload, statusCode);
							if(response!=null && response.length()>0) {
								destContext.set(JsonPath.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), response);
							}
						} catch (Exception e1) {
							logger.error(e1.getMessage());
						}
						
					} else {
						destReq = destContext.json();
						replaceDataBymapping(destReq, payload, (JsonObject) keyValue, statusCode);
					}					
				} else if (keyValue instanceof JsonArray) {
					JsonArray keyValArray = (JsonArray) keyValue;
					for (int i = 0; i < keyValArray.size(); i++) {
						Object arrayVal = keyValArray.get(i);
						if (arrayVal instanceof JsonObject) {
							for (Object arrayChildObjKey : ((JsonObject) arrayVal).keySet()) {
								Object arrayChildObj = ((JsonObject) arrayVal).get(arrayChildObjKey.toString());
								if (arrayChildObj instanceof JsonObject && ((JsonObject) arrayChildObj).has("mapping")) {
									Object destPathkey = JsonPath.read(arrayChildObj.toString(), "$.path");
									Object payloadPathKey = JsonPath.read(arrayChildObj.toString(), "$.mapping.path");
									Object defaultValue=null;
									String pathValue =null;
									
									try {
										defaultValue = JsonPath.read(arrayChildObj.toString(), "$.mapping.additionalDetails.defaultValue");
									} catch (Exception e1) {
										logger.error(e1.getMessage());
									}
									
									try {
										// this is for fetching the payload value of each mapped field
										pathValue = JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
									} catch (Exception e) {
										logger.error(e.getMessage());
										
										try {
											Object alternativeFieldName = JsonPath.read(arrayChildObj.toString(), "$.mapping.additionalDetails.alternativeFieldName");
											System.out.println("alternativeFieldName == "+alternativeFieldName);									

											pathValue = alternativeFieldName.toString();
										} catch (Exception e1) {
											logger.error(e1.getMessage());
										}
									}
									try {
										if(pathValue!=null && pathValue.length()>0) {
											String value=JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
											destContext.set(JsonPath.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))));
											if((value == null || value.length()==0) && defaultValue!=null && defaultValue.toString().length()>0) {
												destContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), defaultValue);
											}
										} else {
											destContext.set(JsonPath.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),  "");
											if(defaultValue!=null && defaultValue.toString().length()>0) {
												destContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), defaultValue);
											}
										}
									} catch (Exception e) {
										if(e instanceof PathNotFoundException) {
											logger.info(payloadPathKey.toString()+" not found for ==  "+destPathkey);
											//payloadContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), "");
										}
									}
																		
									// Write instructions list business logic here
									try {
										Object instructionsList = JsonPath.read(arrayChildObj.toString(), "$.mapping.instructionsList");
										String response = CommonUtil.processBusinessLogic(instructionsList.toString(), payload, statusCode);
										if(response!=null && response.length()>0) {
											destContext.set(JsonPath.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), response);
										}
									} catch (Exception e1) {
										logger.error(e1.getMessage());
									}
									
									
								}
							}
						}
					}
				}
			}
			return destReq;
		}
		return null;
	}

	String applyFtl(String input, String ftlFileName, TemplateManager templateManager) throws Exception {
		String output = null;
		try {
			if (input != null) {
				Map<String, Object> data = new HashMap<>();
				data.put("input", input);

				TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build().getStaticModels();
				data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
				output = templateManager.processTemplate(ftlFileName, data, templateManager.getTemplateDirectory());
			}
		} catch (Exception e) {
			logger.error("Failed to process ftl {} file for request json {}. Reason - {}", ftlFileName, input, e);
			throw new Exception("Template error occured while processing " + ftlFileName);
		}
		return output;
	}

	public String applyFtl(String payload, String ftlFileName, TemplateManager templateManager, ServiceDefinitionDTO definition) throws Exception {
		String output = null;
		try {
			
			if (payload != null) {
				if(definition.getManualMapping() !=null && definition.getManualMapping()) {
					logger.info("ManualMapping == "+definition.getManualMapping());
					JsonObject fullPayload = commonUtil.convertPayloadAsJSONObject(payload);
					JsonObject destReq = commonUtil.convertPayloadAsJSONObject(definition.getDestinationRequestFileData());
					JsonObject outpusst = Objects.nonNull(definition.getDestinationRequestFileData()) ? replaceRequestDataByMapping(destReq, fullPayload, commonUtil.convertPayloadAsJSONObject(definition.getReqMapping()), 0) : fullPayload;
					output = outpusst.toString();
				} else {
					Map<String, Object> data = new HashMap<>();
					data.put("input", payload);
					TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build().getStaticModels();
					data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
					output = templateManager.processTemplate(ftlFileName, data, templateManager.getTemplateDirectory());
				}
			}
			
		} catch (Exception e) {
			logger.error("Failed to process ftl {} file for request json {}. Reason - {}", ftlFileName, payload, e);
			throw new Exception("Template error occured while processing " + ftlFileName);
		}
		return output;
	}

	public String applyFtlResponse(String payload, String ftlFileName, TemplateManager templateManager,
			ServiceDefinitionDTO definition, int statusCodeValue) throws Exception {
		String output = null;
		try {
			
			if (payload != null) {
				if(definition.getManualMapping() !=null && definition.getManualMapping()) {
					JsonObject fullPayload = commonUtil.convertPayloadAsJSONObject(payload);
					JsonObject destReq = commonUtil.convertPayloadAsJSONObject(definition.getSourceResponseFileData());
					
					JsonObject outpusst = Objects.nonNull(definition.getSourceResponseFileData()) ? replaceResponseDataByMapping(fullPayload, destReq, commonUtil.convertPayloadAsJSONObject(definition.getResMapping()), 0) : fullPayload;
					output = outpusst.toString();
					
					if ("XMLTOJSON".equals(definition.getInputFormatType())) {
						org.json.JSONObject jsonObject = new org.json.JSONObject(output);
						output = XML.toString(jsonObject);
					}
				} else {
					JsonObject fullPayload = commonUtil.convertPayloadAsJSONObject(payload);
					Map<String, Object> data = new HashMap<>();
					data.put("input", fullPayload);

					TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build().getStaticModels();
					data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
					output = templateManager.processTemplate(ftlFileName, data, templateManager.getTemplateDirectory());
				}
			}
			
		} catch (Exception e) {
			logger.error("Failed to process ftl {} file for request json {}. Reason - {}", ftlFileName, payload, e);
			throw new Exception("Template error occured while processing " + ftlFileName);
		}
		return output;
	}

	public ResponseEntity<byte[]> executeDownload(String payload, ServiceDefinitionDTO definition, AuditTrail audit) {
		JSONParser jsonParser = new JSONParser();
		logger.info("In executeDownload method ");
		ResponseEntity<byte[]> responseEntity = null;
		long start = System.nanoTime();
		String serviceName = definition.getServiceName();
		String version = String.valueOf(definition.getVersion());
		String operationName = definition.getAppOperationName();
		TemplateManager templateManager = new TemplateManager();

		try {
			String path = templateFilePath + File.separator + serviceName + "_" + version + File.separator
					+ operationName;
			logger.info("templateFilePath = {} ", path);
			templateManager.setTemplateDirectory(path);

			String ftlFileName = definition.getDestinationRequestFileName();
			if (ftlFileName != null && ftlFileName.length() > 0) {
				if (payload != null) {
					String destinationRequest = applyFtl(payload, ftlFileName, templateManager);
					if (destinationRequest != null) {

						// JSONObject destinationRequestJson = (JSONObject) jsonParser.parse(
						// destinationRequest );
						// JSONObject fullPayload = (JSONObject) jsonParser.parse( payload );
						JsonObject destinationRequestJson = commonUtil.convertPayloadAsJSONObject(destinationRequest);
						JsonObject fullPayload = commonUtil.convertPayloadAsJSONObject(payload);

						if (destinationRequestJson != null) {
							logger.info("destinationRequestJson = {}", destinationRequestJson);

							ResponseEntity<String> resEntity = destinationService.execute(destinationRequestJson,
									definition, "byteArray", audit, fullPayload);
							if (resEntity != null) {
								String responseBody = resEntity.getBody();
								if (responseBody != null && !responseBody.isEmpty()
										&& resEntity.getStatusCode() != HttpStatus.INTERNAL_SERVER_ERROR) {
									// Convert destination response body to source response
									String responseFtlFileName = definition.getSourceResponseFileName();
									String sourceResponse = responseBody;
									if (responseFtlFileName != null && responseFtlFileName.length() > 0) {
										sourceResponse = applyFtl(responseBody, responseFtlFileName, templateManager);
									}

									if (sourceResponse != null) {
										responseEntity = new ResponseEntity<>(sourceResponse.getBytes(),
												resEntity.getHeaders(), resEntity.getStatusCode());
									}
								} else {
									if (resEntity != null && resEntity.hasBody()) {
										byte[] resBytes = Base64.getDecoder().decode(resEntity.getBody());
										responseEntity = new ResponseEntity<>(resBytes, resEntity.getHeaders(),
												resEntity.getStatusCode());
									}
								}
							}
						}
					}
				}
			} else {

				JsonObject payloadJson = commonUtil.convertPayloadAsJSONObject(payload);
				ResponseEntity<String> desResponse = destinationService.execute(payloadJson, definition, "byteArray",
						audit, payloadJson);
				if (desResponse != null && desResponse.hasBody()) {
					byte[] resBytes = Base64.getDecoder().decode(desResponse.getBody());
					responseEntity = new ResponseEntity<>(resBytes, desResponse.getHeaders(),
							desResponse.getStatusCode());
				}
			}
		} catch (Exception e) {
			logger.error("Failed to execute with service = {}, operation = {}. Reason - {}", serviceName, operationName,
					e);
			String responseMsg = "{\"status\": \"failure\", \"message\": \"Could not process request. Error :: \" "
					+ e.getMessage() + "}";
			responseEntity = new ResponseEntity<>(responseMsg.getBytes(), HttpStatus.INTERNAL_SERVER_ERROR);
		}

		audit.setDestinationResponse(responseEntity.getBody().toString());
		audit.setDestinationResponseDate(new Date());
		audit.setBackendResponseCode(responseEntity.getStatusCodeValue());

		long end = System.nanoTime();
		long apiTime = TimeUnit.NANOSECONDS.toMillis(end - start);
		logger.info("Execution took {} ms", apiTime);

		return responseEntity;
	}

	private String updateFieldDataRequest(String prePostSetdata, JsonObject payload, String type) {

		try {
			JSONParser jsonParser = new JSONParser();
			// logger.info(" prePostSetdatais is {} payload is {}", prePostSetdata,
			// payload);
			if (StringUtils.isNoneBlank(prePostSetdata, type) && payload != null) {
				JSONArray prePostjson;

				prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							// logger.info("Found mapping data for type {} in prePostSetdata", type);
							String validationKey = json.get("validationKey").toString();
							String fieldName = json.get("fieldName").toString();
							String value = json.get("value").toString();
							if (StringUtils.isNoneBlank(validationKey, fieldName, value)) {

								for (Object key : payload.keySet()) {
									// based on you key types
									String keyStr = (String) key;
									Object keyValue = payload.get(keyStr).getAsString();

									if (keyStr.equals(fieldName)) {
										if (validationKey.equalsIgnoreCase("PREFIX")) {
											keyValue = value + keyValue;
										} else if (validationKey.equalsIgnoreCase("SUFFIX")) {
											keyValue = keyValue + value;
										} else if (validationKey.equalsIgnoreCase("REPLACE")) {
											keyValue = value;
										} 
										// for nested objects iteration if required
										if (keyValue instanceof JSONObject) {
											updateFieldDataRequest(prePostSetdata, (JsonObject) keyValue, type);
										} else {
											payload.addProperty(keyStr, keyValue.toString());
										}
									}
								}
							}
						}
					}
				}
				// logger.info(" payload is {}", payload);
			}
		} catch (ParseException e) {
		}
		return payload.toString();
	}

	private String maskRequestIntoAudit(String prePostSetdata, JsonObject payload, String type) {

		try {
			JSONParser jsonParser = new JSONParser();
			// logger.info(" prePostSetdatais is {} payload is {}", prePostSetdata,
			// payload);
			if (StringUtils.isNoneBlank(prePostSetdata, type) && payload != null) {
				JSONArray prePostjson;

				prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							// logger.info("Found mapping data for type {} in prePostSetdata", type);
							String validationKey = json.get("validationKey").toString();
							String fieldName = json.get("fieldName").toString();
							String value = json.get("value").toString();
							if (StringUtils.isNoneBlank(validationKey, fieldName, value)) {

								for (Object key : payload.keySet()) {
									// based on you key types
									String keyStr = (String) key;
									Object keyValue = payload.get(keyStr).getAsString();

									if (keyStr.equals(fieldName)) {
										if (validationKey.equalsIgnoreCase("MASKING")) {
											keyValue = "xxxxxxx";
										}
										// for nested objects iteration if required
										if (keyValue instanceof JSONObject) {
											updateFieldDataRequest(prePostSetdata, (JsonObject) keyValue, type);
										} else {
											payload.addProperty(keyStr, keyValue.toString());
										}
									}
								}
							}
						}
					}
				}
				// logger.info(" payload is {}", payload);
			}
		} catch (ParseException e) {
		}
		return payload.toString();
	}
	private String updateFieldEncryption(String prePostSetdata, JsonObject payload, String type) throws ParseException {
		JSONParser jsonParser = new JSONParser();
		logger.info(" prePostSetdatais is {} payload is {}", prePostSetdata, payload);
		if (StringUtils.isNoneBlank(prePostSetdata, payload.toString(), type)) {
			JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
			if (prePostjson != null) {

				for (Object info : prePostjson) {
					JSONObject json = (JSONObject) info;
					if (json.containsValue(type)) {
						// logger.info("Found mapping data for type {} in prePostSetdata", type);
						String validationKey = json.get("validationKey").toString();
						String fieldName = json.get("fieldName").toString();
						String encryptionkey = "";
						String encryptionType = "";
						if (json.containsKey("value") && json.get("value").toString()!=null) {
							encryptionkey = json.get("value").toString();
						}
						try {
							if (json.containsKey("encryptionType")) {
								encryptionType = json.get("encryptionType").toString();
							} 
						} catch (Exception e) {
						}
						if (StringUtils.isNoneBlank(validationKey, fieldName)) {

							for (Object key : payload.keySet()) {
								String keyStr = (String) key;
								Object keyValue = payload.get(keyStr).getAsString();

								if (keyStr.equals(fieldName)) {
									if (validationKey.equalsIgnoreCase("ENCRYPT")) {
										try {
											if ("AES".equals(encryptionType)) {
												String encryptedValue = AESEncryption.encryptData(keyValue.toString(),
														encryptionkey);
												keyValue = encryptedValue;
											}
											if ("HmacSHA256".equals(encryptionType)) {
												String encryptedValue = hmacEncryption
														.hmacEncryptionWithHex(keyValue.toString(), encryptionkey);
												keyValue = encryptedValue;
											}
											if ("RSA".equals(encryptionType)) {
												String encryptedValue = rsaEncryption.encryptData(keyValue.toString(),
														encryptionkey);
												keyValue = encryptedValue;
											}
											if ("SHA256_ConcatRequestData".equals(encryptionType)) {
												StringBuffer sb = new StringBuffer();
												for (Object key1 : payload.keySet()) {
													String keyStr1 = (String) key1;
													String keyValue1 = payload.get(keyStr1).getAsString();
													if (!(keyStr1.equalsIgnoreCase(fieldName))) {
														sb.append(keyValue1.toString().toLowerCase());
													}
												}
												sb.append(encryptionkey);
												String encryptedValue = sha256Encryption.getSHA256Hash(sb.toString().toLowerCase());
												keyValue = encryptedValue;
											}
											logger.info(" encryptionType is {} keyValue is {}", encryptionType,
													keyValue);
										} catch (Exception e) {
											logger.error("error at encryption");
										}
										payload.addProperty(keyStr, keyValue.toString());
									}
								}
							}
						}
					}
				}
			}
			logger.info(" payload is {}", payload);
		}
		return payload.toString();
	}

	@Override
	protected void logAndAuditSourceRequest(AuditTrail audit, Object requestData, StringBuffer sourceRequestMaskPattern)
			throws Exception {

	}

	@Override
	protected void logAndAuditDestinationRequest(AuditTrail audit, Object requestData, StringBuffer xmlMaskPattern)
			throws Exception {

	}

	@Override
	protected void logAndAuditSourceResponse(AuditTrail audit, Object responseData, StringBuffer xmlMaskPattern)
			throws Exception {

	}

	@Override
	protected void logAndAuditDestinationResponse(AuditTrail audit, Object responseData, StringBuffer xmlMaskPattern)
			throws Exception {

	}

	@Override
	protected void constructErrorOrWarnInformation(Object responseObj, Object jsonObject, List<FieldList> fieldList)
			throws Exception {
		
	}

}