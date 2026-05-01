package com.finscape.jsontransformer.service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.jpos.iso.IF_CHAR;
import org.jpos.iso.ISOException;
import org.jpos.iso.ISOFieldPackager;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOUtil;
import org.jpos.iso.packager.GenericPackager;
import org.json.XML;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.GsonJsonProvider;
import com.finscape.jsontransformer.freemarker.JsonUtil;
import com.finscape.jsontransformer.freemarker.TemplateManager;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.jsontransformer.util.ISOMsgUtil;
import com.finscape.jsontransformer.util.PostilionMessager;
import com.finscape.commonlib.dto.ISO8583Response;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;

import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.template.Configuration;
import freemarker.template.TemplateHashModel;
import lombok.extern.log4j.Log4j2;

@Service
@Log4j2
public class ISOService  {

	private static final com.jayway.jsonpath.Configuration jPathConfiguration = com.jayway.jsonpath.Configuration
			.builder().jsonProvider(new GsonJsonProvider())
			.build();
	
	@Value("${templateFilePath}")
	private String templateFilePath;
	
	@Autowired 
	ISOMsgUtil isoMsgUtil;

	@Autowired 
	PostilionMessager postilionMessager;
	
    @Autowired
	private Json2JsonService json2jsonService;
    
	@Autowired
	private CommonUtil commonUtil;

	@Autowired
    Environment env;
	
    static int offset;

	public ResponseEntity<Object> execute(JsonObject payload, ServiceDefinitionDTO definition, AuditTrail audit) {
        log.info("in executeV2 method ");

        ResponseEntity< Object > responseEntity = null;
        long start = System.nanoTime();
        String serviceName = definition.getServiceName();
        String operationName = definition.getAppOperationName();
        String version = String.valueOf( definition.getVersion() );	
        //JSONParser jsonParser = new JSONParser();
    	TemplateManager templateManager = new TemplateManager();
        try
        {
            String path = templateFilePath+ File.separator + serviceName + "_" + version + File.separator + operationName;
        	log.info("templateFilePath = {} ", path);
            templateManager.setTemplateDirectory( path );
            
            String ftlFileName = definition.getDestinationRequestFileName();
            if((ftlFileName != null && ftlFileName.length()>0 ) || (definition.getManualMapping()!=null && definition.getManualMapping()))
			{
				if (payload != null) {
					String destinationRequest = applyFtl(payload.toString(), ftlFileName, templateManager, definition);
					if (destinationRequest != null) {
						payload = commonUtil.convertPayloadAsJSONObject(destinationRequest);
						if (payload != null) {
							log.info("destinationRequestJson -- {}", payload);
							ResponseEntity<Object> resEntity = procesISOOperation(payload, definition, null, audit);
							responseEntity = resEntity;
						}
					}
				}
			} else
            {
               // JSONObject payloadJson = (JSONObject) jsonParser.parse( payload );
                responseEntity = procesISOOperation(payload, definition, null, audit);
            }
        }
        catch ( Exception e )
        {
            log.error( "Failed to execute with service = {}, operation = {}. Reason - {}", serviceName, operationName, e  );
            responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Could not process request. Error :: \" " + e.getMessage()  + "}", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        
        //audit.setDestinationResponse( responseEntity.getBody().toString() );
        audit.setDestinationResponseDate( new Date() );
        audit.setBackendResponseCode( responseEntity.getStatusCodeValue() );
        
        long end = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        log.info( "Execution took {} ms", apiTime );
        
        return responseEntity;
    }
	 
	private String applyFtl(String payload, String ftlFileName, TemplateManager templateManager, ServiceDefinitionDTO definition) throws Exception {
		String output = null;
		try {
			
			if (payload != null) {
				if(definition.getManualMapping() !=null && definition.getManualMapping()) {
					log.info("ManualMapping == "+definition.getManualMapping());
					JsonObject fullPayload = commonUtil.convertPayloadAsJSONObject(payload);
					JsonObject destReq = commonUtil.convertPayloadAsJSONObject(definition.getDestinationRequestFileData());
					JsonObject outpusst = new JsonObject();
					if(Objects.nonNull(definition.getDestinationRequestFileData())) {
						outpusst = replaceDataBymappingToIso(destReq, fullPayload, commonUtil.convertPayloadAsJSONObject(definition.getReqMapping()));
					} else {
						outpusst = fullPayload;
					}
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
			log.error("Failed to process ftl {} file for request json {}. Reason - {}", ftlFileName, payload, e);
			throw new Exception("Template error occured while processing " + ftlFileName);
		}
		return output;
	}
	
	private JsonObject replaceDataBymapping(JsonObject destReq, JsonObject payload, JsonObject mapping) {
		if (destReq != null && payload != null && mapping != null) {
			DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(destReq);
			//DocumentContext payloadContext = JsonPath.using(jPathConfiguration).parse(payload);
			for (Object key : mapping.keySet()) {
				// based on you key types
				String keyStr = (String) key;
				Object keyValue = mapping.get(keyStr);
				if (keyValue instanceof JsonObject) {
					if (((JsonObject) keyValue).has("mapping")) {
						Object destPathkey = JsonPath.read(keyValue.toString(), "$.path");
						Object payloadPathKey = JsonPath.read(keyValue.toString(), "$.mapping.path");
						try {
							destContext.set(JsonPath.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
									JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))));
						} catch (Exception e) {
							if(e instanceof PathNotFoundException) {
								log.info(payloadPathKey.toString()+" not found for ==  "+destPathkey);
								//payloadContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), "");
							}
						}
					} else {
						destReq = destContext.json();
						replaceDataBymapping(destReq, payload, (JsonObject) keyValue);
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
									try {
										destContext.set(JsonPath.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
												JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))));
									} catch (Exception e) {
										if(e instanceof PathNotFoundException) {
											log.info(payloadPathKey.toString()+" not found for ==  "+destPathkey);
											//payloadContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))), "");
										}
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
	
	private JsonObject replaceDataBymappingToIso(JsonObject destReq, JsonObject payload, JsonObject mapping) {
		if (destReq != null && payload != null && mapping != null) {
			DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(destReq);
			// DocumentContext payloadContext =
			// JsonPath.using(jPathConfiguration).parse(payload);
			for (Object key : mapping.keySet()) {
				// based on you key types
				String keyStr = (String) key;
				Object keyValue = mapping.get(keyStr);
				if (keyValue instanceof JsonObject) {
					if (((JsonObject) keyValue).has("mapping")) {
						JsonPath destJsonPath = JsonPath.compile("$");
						Object destPathkey = JsonPath.read(keyValue.toString(), "$.path");
						Object payloadPathKey = JsonPath.read(keyValue.toString(), "$.mapping.path");
						Object keyName = JsonPath.read(keyValue.toString(), "$.mapping.name");
						Object isoCode = JsonPath.read(keyValue.toString(), "$.mapping.additionalDetails.isoCode");
						try {
							String pathValue = JsonPath.read(payload.toString(), "$.".concat(
									payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
							JsonPath setKeyPath = JsonPath.compile(
									"$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
							destContext.set(setKeyPath, pathValue);
							if(Objects.nonNull(isoCode) && !keyName.toString().equalsIgnoreCase(isoCode.toString())) {
								destContext.renameKey(destJsonPath, keyName.toString(), isoCode.toString());
							}
						} catch (Exception e) {
							if (e instanceof PathNotFoundException) {
								log.info(payloadPathKey.toString() + " not found for ==  " + destPathkey);
							}
						}
					} else {
						destReq = destContext.json();
						replaceDataBymapping(destReq, payload, (JsonObject) keyValue);
					}
				} else if (keyValue instanceof JsonArray) {
					JsonArray keyValArray = (JsonArray) keyValue;
					for (int i = 0; i < keyValArray.size(); i++) {
						Object arrayVal = keyValArray.get(i);
						if (arrayVal instanceof JsonObject) {
							for (Object arrayChildObjKey : ((JsonObject) arrayVal).keySet()) {
								Object arrayChildObj = ((JsonObject) arrayVal).get(arrayChildObjKey.toString());
								if (arrayChildObj instanceof JsonObject
										&& ((JsonObject) arrayChildObj).has("mapping")) {
									JsonPath destJsonPath = JsonPath.compile("$");
									Object destPathkey = JsonPath.read(arrayChildObj.toString(), "$.path");
									Object payloadPathKey = JsonPath.read(arrayChildObj.toString(), "$.mapping.path");
									Object keyName = JsonPath.read(keyValue.toString(), "$.mapping.name");
									Object isoCode = JsonPath.read(keyValue.toString(),
											"$.mapping.additionalDetails.isoCode");
									try {
										String pathValue = JsonPath.read(payload.toString(), "$.".concat(
												payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
										JsonPath setKeyPath = JsonPath.compile(
												"$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
										destContext.set(setKeyPath, pathValue);
										if(Objects.nonNull(isoCode) && !keyName.toString().equalsIgnoreCase(isoCode.toString())) {
											destContext.renameKey(destJsonPath, keyName.toString(), isoCode.toString());
										}
									} catch (Exception e) {
										if (e instanceof PathNotFoundException) {
											log.info(payloadPathKey.toString() + " not found for ==  " + destPathkey);
											// payloadContext.set(JsonPath.compile("$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)",
											// "[$2]."))), "");
										}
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

	public ResponseEntity<Object> procesISOOperation(JsonObject payload, ServiceDefinitionDTO service,
			String expectedType, AuditTrail audit) {
        ResponseEntity<Object> response = null;
        long start = System.nanoTime();
        ISO8583Response res=new ISO8583Response();
        JsonNode respStr=null;
        try {
            
            audit.setDestinationRequest( payload.toString() );
            audit.setDestinationRequestDate( new Date() );
            
            ObjectMapper mapper = new ObjectMapper();
            
            if (service !=null ) {
                audit.setUrl(service.getIsoHostName()+":"+service.getIsoPortNo()+"/"+service.getIsoChannelName());
                
                log.info("payload -== "+ payload.toString() );
                
                Map<String, String> destinationrequestMap = mapper.readValue(payload.toString(), new TypeReference<Map<String, String>>() {});

    			long startTime = System.currentTimeMillis();
    			audit.setDestinationRequestDate( new Date() );
    			boolean signonstts = true;//postilionMessager.signOn(service);
    			if(signonstts) {
        			ISOMsg isoMsg = buildISOMessage(destinationrequestMap);
    				ISOMsg isoResp = postilionMessager.sendMessage(service, isoMsg);

    				if(isoResp !=null ) {
    					ISO8583Response parsedResponse  = isoMsgUtil.getTransactionStatus(isoResp, destinationrequestMap);
    					audit.setDestinationResponse(parsedResponse.getCbsResponse());
    					respStr = processXMLData(parsedResponse.getCbsResponse(), service);
    					res.setReponseObj(respStr);
    					res.setIsoStatusCode(parsedResponse.getIsoStatusCode());
    					
    					log.info("Status : " + parsedResponse);
    					if ("000".equals(parsedResponse.getIsoStatusCode()) || "114".equals(parsedResponse.getIsoStatusCode()) ) {
        					//String txnRefNo = isoMsgUtil.getTxnRefNo(isoResp);
    						res.setIsoMessageStatus("SUCCESS");
    						HashMap<String, String> error = new HashMap<>();
    						error.put("DESCRIPTION", parsedResponse.getIsoMessageStatus());
    						res.setTxnRefNo(parsedResponse.getTxnRefNo());
    					} else {
    						res.setIsoMessageStatus("FAIL");
    						HashMap<String, String> error = new HashMap<>();
    						error.put("DESCRIPTION", parsedResponse.getIsoMessageStatus());
    						//res.setTxnRefNo(txnRefNo);
    						//res.setMsgList(error);
    					}
    				} else {
    					res.setIsoMessageStatus("FAIL");
    					HashMap<String, String> error = new HashMap<>();
    					error.put("DESCRIPTION", "Unable to Send Message");
    				}
    			} else {
    				res.setIsoMessageStatus("FAIL");
    				HashMap<String, String> error = new HashMap<>();
    				error.put("DESCRIPTION", "Signon Failed");
    			}
    			long endTime = System.currentTimeMillis();
    			audit.setServiceTime( endTime - startTime );
    			
    			audit.setStatus( res.getIsoMessageStatus() );
    			audit.setStatusDescription( res.getIsoMessageStatus() );
    			audit.setDestinationResponseDate( new Date() );
    			audit.setBackendResponseCode( HttpStatus.OK.value() );
            }
			response = new ResponseEntity<>(respStr, HttpStatus.OK);
        } catch (Exception e) {
            log.error(e.getMessage());
            response = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Could not process request. Error :: \" " + e.getMessage()   + "}", HttpStatus.NOT_IMPLEMENTED);
        }
        
        long end = System.nanoTime();
        long serviceTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        audit.setServiceTime( serviceTime );

        log.info( "Execution  took = {} ms", serviceTime );
        
        return response;
    }

    public ISOMsg buildISOMessage(Map<String, String> destinationrequestMap) throws ISOException, IOException {
		String filePath = env.getProperty("templateFilePath")+File.separator+ "iso93ascii.xml";
		InputStream is = Files.newInputStream(Paths.get(filePath));
    	GenericPackager packager = new GenericPackager(is);
        
		ISOFieldPackager f11 = new IF_CHAR(12,"STAN");
		f11.setPad(true);
		packager.setFieldPackager(11,f11);

		String field_127_22 ="127.22";
		String field_127_33 ="127.33";
        ISOMsg isoMsg = new ISOMsg();
        isoMsg.setPackager(packager);
		HashMap<String,String> map= new HashMap<>();
		
        for (Map.Entry<String,String> entry : destinationrequestMap.entrySet()) {
            
    		String isoCode=entry.getKey().toString();
    		String value=entry.getValue().toString();
            if (! (isoCode.startsWith(field_127_22) || isoCode.startsWith(field_127_33)) ) 
			{
            	/*log.info("isoCode = " + isoCode +  ", Value = " + value);
            	if ("4".equals(isoCode)) {
					BigDecimal bd = new BigDecimal(value);
					value = df.format(bd);
					value = String.format("%1$" + 11 + "s", (value.replace(".", ""))).replace(' ', '0');
				}*
            	if ("7".equals(isoCode)) {
            		value =  (new SimpleDateFormat("MMddHHmmss")).format(new Date());// DATE, LOCAL TRANSACTION
				}
            	if ("11".equals(isoCode)) {
            		value =   (new SimpleDateFormat("HHmmss")).format(new Date());// -- SYSTEM TRACE AUDIT NUMBER
				}
            	if ("12".equals(isoCode)) {
            		value =  (new SimpleDateFormat("yyyyMMddHHmmss")).format(new Date()); // --TIME, LOCAL TRANSACTION
				}
            	if ("13".equals(isoCode)) {
            		value =   (new SimpleDateFormat("MMdd")).format(new Date()); // DATE, LOCAL TRANSACTION
				}
            	if ("17".equals(isoCode)) {
            		value =  (new SimpleDateFormat("yyyyMMdd")).format(new Date()); // --TIME, LOCAL TRANSACTION
				} */
				isoMsg.set(isoCode, value);
			}
        }

		for (Map.Entry<String, String> entry : destinationrequestMap.entrySet()) {
			String mainISOCode = entry.getKey().toString();
			String value = entry.getValue().toString();

			if (mainISOCode.startsWith(field_127_22)) {
				String isoCode = mainISOCode.substring(7, mainISOCode.length());
				String mainField = "";
				String fieldKey = getFieldLengths(isoCode);
				String fieldValue = getFieldLengths(value);
				if (map.get(isoCode) != null) {
					mainField = map.get(isoCode);
					mainField = mainField + fieldKey + fieldValue;
				} else {
					mainField = mainField + fieldKey + fieldValue;
				}
				map.put(field_127_22, mainField);
			}
			if (mainISOCode.startsWith(field_127_33)) {
				map.put(mainISOCode, value);
			}
		}

		for (Map.Entry<String,String> entry : map.entrySet()) {  
            isoMsg.set(entry.getKey(), entry.getValue());
    	} 
		
		/*isoMsg.set(0, "1200");
		isoMsg.set(2, "0001021250919601");
		isoMsg.set(3, "310000");
		isoMsg.set(11, "9757061");
		isoMsg.set(12, "20251205173649");
		isoMsg.set(17, "20251205");
		isoMsg.set(24, "200");
		isoMsg.set(32, "000005");
		isoMsg.set(37, "9757061");
		isoMsg.set(41, "0000000000000005");
		isoMsg.set(49, "NZD");
		isoMsg.set(102, "       05  17980   0000000000000000");
		isoMsg.set(123, "MBK");
		isoMsg.set(125, "ACCTSUMRY");
		isoMsg.set(126, "000000395");*/

		printIsoMsg(isoMsg);
		printISOMessage(isoMsg);
        return isoMsg;
    }

    public static String getFieldLengths(String f127_22) {
        int lengthOfLength = Integer.toString(f127_22.length()).length();
        int lengthOf = f127_22.length();
        String value = lengthOfLength + "" + lengthOf + "" + f127_22;
        return value;
    }
	
	public static void printIsoMsg(ISOMsg isoMsg) {
		try {
			// Pack ISO message
			byte[] data;
			data = isoMsg.pack();
			
			byte[] request = isoMsg.pack();
			log.info("HEX REQUEST >>> {}", ISOUtil.hexString(request));
			
			// Header
			String timestamp = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss.SSS").format(new Date());
			log.info("Request Sent At: %s Sent %d Bytes%n", timestamp, data.length);
			// Hex + ASCII dump (16 bytes per line)
			log.info(ISOUtil.hexdump(data));
		} catch (ISOException e) {
			log.info("error while Printing the iso message");
			e.printStackTrace();
		}
	}    
    
    private void printISOMessage(ISOMsg isoMsg) {
		try {
			System.out.printf("MTI = %s%n", isoMsg.getMTI());
			for (int i = 1; i <= isoMsg.getMaxField(); i++) {
				if (isoMsg.hasField(i)) {
					System.out.printf("Field (%s) = %s%n", i, isoMsg.getString(i));
				}
			}
			if (isoMsg.getString("127.22") != null) {

				System.out.println("Field (127.02) : " + isoMsg.getString("127.002"));
				// System.out.println("Field (127.012) : " + isoMsg.getString("127.012"));
				System.out.println("Field (127.13) : " + isoMsg.getString("127.013"));
				// System.out.println("Field (127.014) : " + isoMsg.getString("127.014"));
				// System.out.println("Field (127.020) : " + isoMsg.getString("127.020"));
				System.out.println("Field (127.33) : " + isoMsg.getString("127.033"));
				Map<String, String> structuredDataMap = new HashMap<>();
				String f127_22 = isoMsg.getString("127.22");
				// System.out.println("f127_22 == "+f127_22);
				while (f127_22 != null && offset < f127_22.length()) {
					int lengthOfLengthOfTag = Integer.parseInt(getData(f127_22, 1));
					int lengthOfTag = Integer.parseInt(getData(f127_22, lengthOfLengthOfTag));
					String tag = getData(f127_22, lengthOfTag);
					int lengthOfLengthOfValue = Integer.parseInt(getData(f127_22, 1));
					int lengthOfValue = Integer.parseInt(getData(f127_22, lengthOfLengthOfValue));
					String value = getData(f127_22, lengthOfValue);
					// System.out.println(tag + ":" + value);
					System.out.printf("Field (%s) = %s%n", tag, value);
					structuredDataMap.put(tag, value);
				}
			}
		} catch (ISOException e) {
            e.printStackTrace();
        }
    }
    
    private static String getData(String f127_22,int size) {
        return f127_22.substring(offset, offset += size);
    }
    
	private JsonNode processXMLData(Object xmlStr, ServiceDefinitionDTO service) {
		org.json.JSONObject responseObject = XML.toJSONObject(xmlStr.toString());
		String updatedStr = updateKeys(responseObject.toString());
		log.info("Hi updatedStr == " + updatedStr);
		ObjectMapper objectMapper = new ObjectMapper();
		String sourceResponse = "";
		JsonNode node = null;
		try {
			node = objectMapper.readTree(updatedStr);

			if(node !=null && service.getSourceResponseFileName() !=null && service.getSourceResponseFileName().length()>0 ) {
            	TemplateManager templateManager = new TemplateManager();
                String path = templateFilePath+ File.separator + service.getServiceName() + "_" + service.getVersion() + File.separator  + service.getAppOperationName();
            	log.info("templateFilePath = {} ", path);
                templateManager.setTemplateDirectory( path );
				sourceResponse = json2jsonService.applyFtlResponse(node.toString(), service.getSourceResponseFileName(), templateManager, service, 200);
				node = objectMapper.readTree(sourceResponse);
				log.info("sourceRespons "+sourceResponse);
			}
			
		} catch (Exception e) {
		}
		return node;
	}

    private String updateKeys( String input )
    {
        final String regex = "(\\\"[\\w:\\.-]*\\\":\\s*)";
        final Pattern pattern = Pattern.compile( regex, Pattern.MULTILINE );
        final Matcher matcher = pattern.matcher( input );

        while ( matcher.find() )
        {
            String key = matcher.group( 0 );
            String modifiedKey = StringUtils.substringBefore( StringUtils.substringAfter( key, "\"" ), "\":" );
            if ( modifiedKey.contains( ":" ) )
                modifiedKey = modifiedKey.replace( ":", StringUtils.EMPTY );
            if ( modifiedKey.contains( "-" ) )
                modifiedKey = modifiedKey.replace( "-", "_" );
            if ( modifiedKey.contains( "." ) )
                modifiedKey = modifiedKey.replace( ".", "_" );

            input = input.replace( key, "\""+ modifiedKey +"\":" );
        }

        return input;
    }

    
    
}