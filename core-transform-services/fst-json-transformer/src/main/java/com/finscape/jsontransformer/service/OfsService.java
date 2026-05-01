package com.finscape.jsontransformer.service;

import java.io.File;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.apache.commons.lang3.StringUtils;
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

import com.google.gson.JsonObject;
import com.finscape.jsontransformer.freemarker.JsonUtil;
import com.finscape.jsontransformer.freemarker.TemplateManager;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.jsontransformer.util.HMACEncryption;
import com.finscape.jsontransformer.util.OsfCommonUtil;
import com.finscape.jsontransformer.util.RSAEncryption;
import com.finscape.jsontransformer.util.SHA256Encryption;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.utils.AESEncryption;

import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.template.Configuration;
import freemarker.template.TemplateHashModel;

@Service
public class OfsService  {
	
	static Logger logger = LoggerFactory.getLogger(OfsService.class);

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
	
	@Autowired
	private OsfCommonUtil OsfCommonUtil;
	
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
        	
        	String response = OsfCommonUtil.socketData( payload,definition);
        	logger.info("Response from the Socket : " + response);
        	 if(response!=null ) {
                audit.setDestinationResponse(response);
            }
        	String object = "";
        	object = OsfCommonUtil.convertResponseAsJSONObject(response);
        	logger.info("Response from the Socket : " + response);
        
        	responseEntity = new ResponseEntity<>(object,HttpStatus.OK);
        
        }
        catch ( Exception e )
        {
        	e.printStackTrace();
        	boolean coreFail=false;
        	String message = "t24 Server is Down";
        	if(e.getMessage().equalsIgnoreCase("2"))
        		coreFail=true;
        		
            logger.error( "Failed to execute with service = {}, operation = {}. Reason - {}", serviceName, operationName, e.getMessage() );
            if(coreFail)
            	responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Could not process request. Error :: \" " + message  +"}", HttpStatus.INTERNAL_SERVER_ERROR);
            else
            responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Could not process request. Error :: \" " + e.getMessage()  +"}", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        
       
        audit.setDestinationResponseDate( new Date() );
        audit.setBackendResponseCode( responseEntity.getStatusCodeValue() );
        
        long end = System.nanoTime();
        long serviceTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        logger.info( "Service Execution took {} ms", serviceTime );
        audit.setServiceTime(serviceTime);
       
        return responseEntity;
    }
	
	
	
	String applyFtl( String input, String ftlFileName, TemplateManager templateManager ) throws Exception
    {
	    String output = null;
        try
        {
            if( input != null )
            {
                Map<String, Object> data = new HashMap<>();
                data.put( "input", input );
    
                TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build().getStaticModels();
                data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
                output = templateManager.processTemplate( ftlFileName, data, templateManager.getTemplateDirectory()  );
            }
        }
        catch ( Exception e )
        {
            logger.error( "Failed to process ftl {} file for request json {}. Reason - {}", ftlFileName, input, e );
            throw new Exception("Template error occured while processing " + ftlFileName );
        }
        return output;
    }
	
	public ResponseEntity< byte[] > executeDownload( String payload, ServiceDefinitionDTO definition, AuditTrail audit )
    {
		JSONParser jsonParser = new JSONParser();
        logger.info("In executeDownload method ");
        ResponseEntity< byte[] > responseEntity = null;
        long start = System.nanoTime();
        String serviceName = definition.getServiceName();
        String version = String.valueOf( definition.getVersion() );
        String operationName = definition.getAppOperationName();
    	TemplateManager templateManager = new TemplateManager();

        try
        {
            String path = templateFilePath+ File.separator + serviceName + "_" + version + File.separator + operationName;
        	logger.info("templateFilePath = {} ", path);
            templateManager.setTemplateDirectory( path );
            
            String ftlFileName = definition.getDestinationRequestFileName();
            if( ftlFileName != null && ftlFileName.length()>0 )
            {
                if( payload != null )
                {
                    String destinationRequest = applyFtl( payload, ftlFileName,templateManager );
                    if( destinationRequest != null )
                    {

                        //JSONObject destinationRequestJson = (JSONObject) jsonParser.parse( destinationRequest );
                        //JSONObject fullPayload = (JSONObject) jsonParser.parse( payload );
                    	JsonObject destinationRequestJson = commonUtil.convertPayloadAsJSONObject( destinationRequest );
                    	JsonObject fullPayload = commonUtil.convertPayloadAsJSONObject(payload);

                        if( destinationRequestJson != null )
                        {
                        	logger.info("destinationRequestJson = {}", destinationRequestJson);

                            ResponseEntity< String > resEntity = destinationService.execute( destinationRequestJson, definition, "byteArray", audit, fullPayload );
                            if( resEntity != null )
                            {
                                String responseBody = resEntity.getBody();
                                if( responseBody != null && !responseBody.isEmpty() && resEntity.getStatusCode()!=HttpStatus.INTERNAL_SERVER_ERROR)
                                {
                                    //Convert destination response body to source response
                                    String responseFtlFileName = definition.getSourceResponseFileName();
                                    String sourceResponse=responseBody;
                                    if(responseFtlFileName!=null && responseFtlFileName.length()>0) {
                                        sourceResponse = applyFtl( responseBody, responseFtlFileName, templateManager);
                                    }
                                    
                                    if( sourceResponse != null )
                                    {
                                        responseEntity = new ResponseEntity<>( sourceResponse.getBytes(), resEntity.getHeaders(), resEntity.getStatusCode());
                                    }
                                }
                                else
                                {
                                    if( resEntity != null && resEntity.hasBody() )
                                    {
                                    	byte[] resBytes = Base64.getDecoder().decode(resEntity.getBody());
                                    	responseEntity = new ResponseEntity<>( resBytes, resEntity.getHeaders(), resEntity.getStatusCode() );
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else
            {
            	
            	JsonObject payloadJson = commonUtil.convertPayloadAsJSONObject(payload);
                ResponseEntity<String> desResponse = destinationService.execute( payloadJson, definition, "byteArray", audit,payloadJson );
                if( desResponse != null && desResponse.hasBody() )
                {
                	byte[] resBytes = Base64.getDecoder().decode(desResponse.getBody());
                	responseEntity = new ResponseEntity<>( resBytes, desResponse.getHeaders(), desResponse.getStatusCode() );
                }
            }
        }
        catch ( Exception e )
        {
            logger.error( "Failed to execute with service = {}, operation = {}. Reason - {}", serviceName, operationName, e  );
            String responseMsg = "{\"status\": \"failure\", \"message\": \"Could not process request. Error :: \" " + e.getMessage() + "}";
            responseEntity = new ResponseEntity<>( responseMsg.getBytes(),  HttpStatus.INTERNAL_SERVER_ERROR);
        }
        
        audit.setDestinationResponse( responseEntity.getBody().toString() );
        audit.setDestinationResponseDate( new Date() );
        audit.setBackendResponseCode( responseEntity.getStatusCodeValue() );
        
        long end = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        logger.info( "Execution took {} ms", apiTime );
        
        return responseEntity;
    }

	private String updateFieldDataResponseOld(String prePostSetdata, String payload, String type) throws ParseException {
		
    	JSONParser jsonParser = new JSONParser();
		String validationKey = null;
		String fieldName = null;
		String value = null;
		if (StringUtils.isNoneBlank(prePostSetdata, payload, type)) {
			JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
			if (prePostjson != null) {
				for (Object info : prePostjson) {
					JSONObject json = (JSONObject) info;
					if (json.containsValue(type)) {
						logger.info("Found mapping data for type {} in prePostSetdata", type);
						validationKey = json.get("validationKey").toString();
						fieldName = json.get("fieldName").toString();
						value = json.get("value").toString();

						if (StringUtils.isNoneBlank(validationKey, fieldName, value) && payload.contains(fieldName)) {
							String updatedFieldMapping = null;

							fieldName = "\"" + fieldName + "\": ";
							String fieldMapping = StringUtils.substringBetween(StringUtils.substringAfter(payload, fieldName), "\"");
							if (validationKey.equalsIgnoreCase("PREFIX")) {
								updatedFieldMapping = value + fieldMapping;
							} else if (validationKey.equalsIgnoreCase("SUFFIX")) {
								updatedFieldMapping = fieldMapping + value;
							} else if (validationKey.equalsIgnoreCase("MASKING")) {
								updatedFieldMapping = "********";
							}
							fieldMapping = fieldName + "\"" + fieldMapping + "\"";
							updatedFieldMapping = fieldName + "\"" + updatedFieldMapping + "\"";
							payload = payload.replace(fieldMapping, updatedFieldMapping);
						}
					}
				}
			}
		}
		return payload;
	}
	
	private String updateFieldDataRequest(String prePostSetdata, JsonObject payload, String type) {

		try {
			JSONParser jsonParser = new JSONParser();
			// logger.info(" prePostSetdatais is {} payload is {}", prePostSetdata,
			// payload);
			if (StringUtils.isNoneBlank(prePostSetdata, payload.toString(), type)) {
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
									Object keyValue = payload.get(keyStr);

									if (keyStr.equals(fieldName)) {
										if (validationKey.equalsIgnoreCase("PREFIX")) {
											keyValue = value + keyValue;
										} else if (validationKey.equalsIgnoreCase("SUFFIX")) {
											keyValue = keyValue + value;
										} else if (validationKey.equalsIgnoreCase("REPLACE")) {
											keyValue = value;
										} else if (validationKey.equalsIgnoreCase("MASKING")) {
											keyValue = "********";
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
						//logger.info("Found mapping data for type {} in prePostSetdata", type);
						String validationKey = json.get("validationKey").toString();
						String fieldName = json.get("fieldName").toString();
						String encryptionkey = "";
						String encryptionType = "";
						if (json.containsKey("value")) {
							encryptionkey = json.get("value").toString();
						}
						if (json.containsKey("encryptionType")) {
							encryptionType = json.get("encryptionType").toString();
						}
						if (StringUtils.isNoneBlank(validationKey, fieldName)) {

							for (Object key : payload.keySet()) {
								String keyStr = (String) key;
								Object keyValue = payload.get(keyStr).getAsString();

								if (keyStr.equals(fieldName)) {
									if (validationKey.equalsIgnoreCase("ENCRYPT")) {
										try {
											if("AES".equals(encryptionType)) {
												String encryptedValue = AESEncryption.encryptData(keyValue.toString(), encryptionkey);
												keyValue = encryptedValue;
											} if("HmacSHA256".equals(encryptionType)) {
												String encryptedValue = hmacEncryption.hmacEncryptionWithHex(keyValue.toString(), encryptionkey);
												keyValue = encryptedValue;
											} if("RSA".equals(encryptionType)) {
												String encryptedValue = rsaEncryption.encryptData(keyValue.toString(), encryptionkey);
												keyValue = encryptedValue;
											} if("SHA256_ConcatRequestData".equals(encryptionType)) {
												StringBuffer sb=new StringBuffer();
												for (Object key1 : payload.keySet()) {
													String keyStr1 = (String) key1;
													String keyValue1 = payload.get(keyStr1).getAsString();
													if (!(keyStr1.equalsIgnoreCase( fieldName))) {
														sb.append(keyValue1.toString().toLowerCase());
													}
												}
												sb.append(encryptionkey);
												String encryptedValue = sha256Encryption.getSHA256Hash(sb.toString());
												keyValue = encryptedValue;
											}
											logger.info(" encryptionType is {} keyValue is {}", encryptionType, keyValue);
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
	
	

}
