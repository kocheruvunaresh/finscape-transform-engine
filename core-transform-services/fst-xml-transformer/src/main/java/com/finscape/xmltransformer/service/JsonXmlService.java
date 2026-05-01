package com.finscape.xmltransformer.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;
import jakarta.xml.soap.SOAPPart;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.TransformerFactoryConfigurationError;
import javax.xml.transform.dom.DOMResult;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.sax.SAXSource;
import javax.xml.transform.stream.StreamResult;

import org.apache.commons.lang3.StringUtils;
import org.json.XML;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.data.repository.query.Param;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.Text;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import com.finscape.xmltransformer.exception.RecordNotFoundException;
import com.finscape.xmltransformer.utils.GenerateJavaObjectFromXMLFile;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.SystemType;
import com.finscape.commonlib.repository.IpWhitelistRepository;
import com.finscape.commonlib.repository.StaticPropertyRepository;

@Service
public class JsonXmlService {

    @Autowired
    Environment env;
    
    @Autowired
    private DestinationService destinationService;

	@Autowired
	private IpWhitelistRepository ipWhitelistRepository;
	
	@Autowired
	private StaticPropertyRepository staticPropertyRepository;
    
    Logger logger = LoggerFactory.getLogger(JsonXmlService.class);

	public Object process(String payload, ServiceDefinitionDTO serviceDefinitionDto, String fullPayload, AuditTrail auditTrail ) throws Exception {
        Object sourceResponse = null;
        JSONParser jsonParser = new JSONParser();
        
        long start = System.nanoTime();
        
        if ( serviceDefinitionDto.getOperationID() != null ) {
            System.out.println("serviceID" + serviceDefinitionDto.getServiceID() + " --- operationID --- " + serviceDefinitionDto.getOperationID() );
            
            if (serviceDefinitionDto.getBackendSystem().equals(SystemType.FINACLE.value())) {
                if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                    payload = updateFieldDataRequest( serviceDefinitionDto.getPrePostSetdata(), payload, "REQUEST", jsonParser );
                }
                sourceResponse = invokeFCUBSServiceClient(payload, serviceDefinitionDto, fullPayload, auditTrail);
			} else if (serviceDefinitionDto.getBackendSystem().equals(SystemType.FLEXCUBE.value())
					|| serviceDefinitionDto.getBackendSystem().equals(SystemType.AXIS_Service.value())
					|| serviceDefinitionDto.getBackendSystem().equals(SystemType.Service_Without_https.value())
					|| serviceDefinitionDto.getBackendSystem().equals(SystemType.Service_With_https.value())) {
                if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                    fullPayload =  updateFieldDataRequest( serviceDefinitionDto.getPrePostSetdata(), fullPayload, "REQUEST", jsonParser );
                }
                sourceResponse = invokeFCUBSServiceClient(payload, serviceDefinitionDto, fullPayload, auditTrail);
            } else {
                if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                    payload = updateFieldDataRequest( serviceDefinitionDto.getPrePostSetdata(), payload, "REQUEST", jsonParser );
                }
                sourceResponse = invokeFCUBSServiceClient(payload, serviceDefinitionDto, fullPayload, auditTrail);
            }
            
            if(serviceDefinitionDto.getSourceResponseFileName() !=null && serviceDefinitionDto.getSourceResponseFileName().length()>0) {
                JSONObject jsonObject = (JSONObject) jsonParser.parse( sourceResponse.toString() );
                sourceResponse = jsonObject.toJSONString();
                
                if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                    sourceResponse = updateFieldDataResponse( serviceDefinitionDto.getPrePostSetdata(), sourceResponse.toString(), "RESPONSE", jsonParser );
                }
            }

        } else {
            logger.error("Operation not found!!!");
            throw new RecordNotFoundException("Operation is invalid!!");
        }
        
        long end = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );

        logger.info( "Execution took {} ms", apiTime );
        
        return sourceResponse;
    }

   public String invokeJson2XmlServiceClient(String payload, ServiceDefinitionDTO serviceDefinitionDto, AuditTrail auditTrail ) throws Exception {
        String response = null;
        String finalResponse = null;

        JSONObject fileNames= getTemplateFileNames(serviceDefinitionDto);
        String templateName = fileNames.get("templateName").toString();
        String templatePath = fileNames.get("templatePath").toString();
        String responseTemplateName = fileNames.get("responseTemplateName").toString();

        JSONParser jsonParser = new JSONParser();
        JSONObject reqHeaders=new JSONObject();
        if(serviceDefinitionDto.getHttpHeader()!=null && serviceDefinitionDto.getHttpHeader().length()>0) {
            reqHeaders = (JSONObject) jsonParser.parse(serviceDefinitionDto.getHttpHeader());
        }

        String str = new GenerateJavaObjectFromXMLFile().process1(templatePath, templateName, payload, reqHeaders, serviceDefinitionDto);
        logger.info ("XML Generated {}", str);

        response = destinationService.executeJson2XmlServiceClient( serviceDefinitionDto, str, auditTrail );
        
        logger.info ("response ----------------------------- " );
        logger.info (response);
        
        if(serviceDefinitionDto.getSourceResponseFileName() !=null && serviceDefinitionDto.getSourceResponseFileName().length()>0) {
            org.json.JSONObject responseObject = XML.toJSONObject( response );
            String updatedResponse = updateKeys( responseObject.toString() );
            logger.info ("After Response -- {}", updatedResponse);
            String xmlToJsonResponse = new GenerateJavaObjectFromXMLFile().processXmlResponseToJson(templatePath, responseTemplateName, updatedResponse );
            logger.info( "After applying to json = {}", xmlToJsonResponse );
        	finalResponse = xmlToJsonResponse;
		} else {
			finalResponse =  response;
        }
        
        return finalResponse;
    }

	public String invokeFCUBSServiceClient(String payloadBody, ServiceDefinitionDTO serviceDefinitionDto, String fullPayload, AuditTrail auditTrail ) throws Exception {
		String response = null;
        JSONParser jsonParser = new JSONParser();
        JSONObject reqHeaders = (JSONObject) jsonParser.parse(serviceDefinitionDto.getHttpHeader());
        String str="";
        String templatePath =  env.getProperty("configurator_templatepath") + serviceDefinitionDto.getServiceName() + "_" + serviceDefinitionDto.getVersion() + File.separator + serviceDefinitionDto.getAppOperationName() + File.separator;

        if(serviceDefinitionDto.getDestinationRequestFileName()!=null && serviceDefinitionDto.getDestinationRequestFileName().length()>0) {
            JSONObject fileNames= getTemplateFileNames(serviceDefinitionDto);
            String templateName = fileNames.get("templateName").toString();

            str = new GenerateJavaObjectFromXMLFile().process1(templatePath, templateName, fullPayload, reqHeaders, serviceDefinitionDto);
        } else {
            str = payloadBody;
        }
        
        logger.info ("jsonMapping.getContentType() ------  {}", serviceDefinitionDto.getContentType());
        logger.info ("DestinationRequest ------  {}", str);

		if (serviceDefinitionDto.getBackendSystem().equals(SystemType.AXIS_Service.value())) {
            response = destinationService.callAxisService( serviceDefinitionDto, str, auditTrail );

		} else if (serviceDefinitionDto.getBackendSystem().equals(SystemType.Service_With_https.value())) {
            response = destinationService.callAxisService_Https( serviceDefinitionDto, str, auditTrail  );

		} else if (serviceDefinitionDto.getBackendSystem().equals(SystemType.Service_Without_https.value())) {
            response = destinationService.callHttpURLConnection( serviceDefinitionDto, str, auditTrail  );

        } else if (serviceDefinitionDto.getBackendSystem().equals(SystemType.FLEXCUBE.value())) {
            response = destinationService.callHttpURLConnection( serviceDefinitionDto, str, auditTrail  );
        } else {
            response = destinationService.callHttpURLConnection( serviceDefinitionDto, str, auditTrail  );
        }
		 
        String xmlToJsonResponse="";
        if(serviceDefinitionDto.getSourceResponseFileName() !=null && serviceDefinitionDto.getSourceResponseFileName().length()>0) {
	        String updatedResponse = response;
        	if(!(SystemType.Service_Without_https.equals(serviceDefinitionDto.getBackendSystem()))) {
                org.json.JSONObject responseObject = XML.toJSONObject( response );
    	        updatedResponse = updateKeys( responseObject.toString() );
    	        logger.info ("After Response -- {}", updatedResponse);
        	}
        	
        	String responseTemplateName = serviceDefinitionDto.getSourceResponseFileName().substring(0, serviceDefinitionDto.getSourceResponseFileName().indexOf(".ftl"));
        	
            xmlToJsonResponse = new GenerateJavaObjectFromXMLFile().processXmlResponseToJson(templatePath, responseTemplateName, updatedResponse );
        } else {
            xmlToJsonResponse =  response;
        }
        return xmlToJsonResponse;
    }   

	public ResponseEntity<Object> processResponseEntity(String payload, ServiceDefinitionDTO serviceDefinitionDto, String fullPayload, AuditTrail auditTrail ) throws Exception {
       
		ResponseEntity<Object> mainResponse=null;
		ResponseEntity<Object> sourceResponse = null;
        JSONParser jsonParser = new JSONParser();
		String responseStr = "";

        long start = System.nanoTime();
        
        if ( serviceDefinitionDto.getOperationID() != null ) {
            //System.out.println("serviceID" + serviceDefinitionDto.getServiceID() + " --- operationID --- " + serviceDefinitionDto.getOperationID() );
            
            if (serviceDefinitionDto.getBackendSystem().equals(SystemType.FINACLE.value())) {
                if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                    payload = updateFieldDataRequest( serviceDefinitionDto.getPrePostSetdata(), payload, "REQUEST", jsonParser );
                }
                sourceResponse = invokeFCUBSServiceClientResponseEntity(payload, serviceDefinitionDto, fullPayload, auditTrail);
			} else if (serviceDefinitionDto.getBackendSystem().equals(SystemType.FLEXCUBE.value())
					|| serviceDefinitionDto.getBackendSystem().equals(SystemType.AXIS_Service.value())
					|| serviceDefinitionDto.getBackendSystem().equals(SystemType.Service_Without_https.value())
					|| serviceDefinitionDto.getBackendSystem().equals(SystemType.Service_With_https.value())) {
                if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                    fullPayload =  updateFieldDataRequest( serviceDefinitionDto.getPrePostSetdata(), fullPayload, "REQUEST", jsonParser );
                }
                sourceResponse = invokeFCUBSServiceClientResponseEntity(payload, serviceDefinitionDto, fullPayload, auditTrail);
            } else {
                if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                    payload = updateFieldDataRequest( serviceDefinitionDto.getPrePostSetdata(), payload, "REQUEST", jsonParser );
                }
                sourceResponse = invokeFCUBSServiceClientResponseEntity(payload, serviceDefinitionDto, fullPayload, auditTrail);
            }
            
            if(serviceDefinitionDto.getSourceResponseFileName() !=null && serviceDefinitionDto.getSourceResponseFileName().length()>0) {
                JSONObject jsonObject = (JSONObject) jsonParser.parse( sourceResponse.getBody().toString() );
                responseStr = jsonObject.toJSONString();
                
                if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                	responseStr = updateFieldDataResponse( serviceDefinitionDto.getPrePostSetdata(), sourceResponse.getBody().toString(), "RESPONSE", jsonParser );
                }
            }else {
                responseStr = sourceResponse.getBody().toString();

            	 if(serviceDefinitionDto.getPrePostSetdata()!=null && serviceDefinitionDto.getPrePostSetdata().length() > 0 ) {
                 	responseStr = updateFieldDataResponse( serviceDefinitionDto.getPrePostSetdata(), sourceResponse.getBody().toString(), "RESPONSE", jsonParser );
                 }
            }
            
            if ("XMLTOXML".equalsIgnoreCase( serviceDefinitionDto.getInputFormatType())) {
            	responseStr = XML.toString(new org.json.JSONObject(responseStr));
    		} 

        } else {
            logger.error("Operation not found!!!");
            throw new RecordNotFoundException("Operation is invalid!!");
        }
        
        long end = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );

        logger.info( "Execution took {} ms", apiTime );
        
        HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "application/json");
		mainResponse =  new ResponseEntity<Object> (responseStr, headers, HttpStatus.valueOf(sourceResponse.getStatusCode().value()));
		
        return mainResponse;
    }	
	
	public ResponseEntity<Object> invokeFCUBSServiceClientResponseEntity(String payloadBody,
			ServiceDefinitionDTO serviceDefinitionDto, String fullPayload, AuditTrail auditTrail) throws Exception {
		ResponseEntity<Object> response = null;
		ResponseEntity<Object> mainResponse = null;
        JSONParser jsonParser = new JSONParser();
        JSONObject reqHeaders = (JSONObject) jsonParser.parse(serviceDefinitionDto.getHttpHeader());
        String str="";
        String templatePath =  env.getProperty("configurator_templatepath") + serviceDefinitionDto.getServiceName() + "_" + serviceDefinitionDto.getVersion() + File.separator + serviceDefinitionDto.getAppOperationName() + File.separator;

        if (serviceDefinitionDto.getManualMapping() != null && serviceDefinitionDto.getManualMapping()) {
            str = new GenerateJavaObjectFromXMLFile().process1(templatePath, "", fullPayload, reqHeaders, serviceDefinitionDto);
		} else if(serviceDefinitionDto.getDestinationRequestFileName()!=null && serviceDefinitionDto.getDestinationRequestFileName().length()>0) {
            JSONObject fileNames= getTemplateFileNames(serviceDefinitionDto);
            String templateName = fileNames.get("templateName").toString();

            str = new GenerateJavaObjectFromXMLFile().process1(templatePath, templateName, fullPayload, reqHeaders, serviceDefinitionDto);
		} else {
			str = payloadBody;
        }
		if (serviceDefinitionDto.getUri1() != null && serviceDefinitionDto.getUri1().length() > 0 && serviceDefinitionDto.getUri2() != null && serviceDefinitionDto.getUri2().length() > 0) {
			str = manipulateSOAPRequest(str, serviceDefinitionDto);
        }
        logger.info ("jsonMapping.getContentType() ------  {}", serviceDefinitionDto.getContentType());
        logger.info ("DestinationRequest ------  {}", str);

		if (serviceDefinitionDto.getBackendSystem().equals(SystemType.AXIS_Service.value())) {
            response = destinationService.callAxisServiceResponseEntity( serviceDefinitionDto, str, auditTrail );

		} else if (serviceDefinitionDto.getBackendSystem().equals(SystemType.Service_With_https.value())) {
           response = destinationService.callAxisService_HttpsResponseEntity( serviceDefinitionDto, str, auditTrail  );

		} else if (serviceDefinitionDto.getBackendSystem().equals(SystemType.Service_Without_https.value())) {
            response = destinationService.callHttpURLConnectionResponseEntity( serviceDefinitionDto, str, auditTrail  );

        } else if (serviceDefinitionDto.getBackendSystem().equals(SystemType.FLEXCUBE.value())) {
            response = destinationService.callHttpURLConnectionResponseEntity( serviceDefinitionDto, str, auditTrail  );
        } else {
            response = destinationService.callHttpURLConnectionResponseEntity( serviceDefinitionDto, str, auditTrail  );
        }
		 
        String xmlToJsonResponse="";
        HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", serviceDefinitionDto.getContentType());
        if(serviceDefinitionDto.getSourceResponseFileName() !=null && serviceDefinitionDto.getSourceResponseFileName().length()>0) {
	        String updatedResponse = response.getBody().toString();
	        headers.set( "Content-Type", "application/json" );
            org.json.JSONObject responseObject = XML.toJSONObject( response.getBody().toString() );
	        updatedResponse = updateKeys( responseObject.toString() );
	        logger.info ("After Response -- {}", updatedResponse);

        	if(serviceDefinitionDto.getManualMapping()!=null && serviceDefinitionDto.getManualMapping()) {
        		org.json.JSONObject sourceResFileData = null;
        		if ("XMLTOXML".equalsIgnoreCase(serviceDefinitionDto.getInputFormatType())) {
        			sourceResFileData = XML.toJSONObject(serviceDefinitionDto.getSourceResponseFileData());
        		} else {
        			sourceResFileData = new org.json.JSONObject(serviceDefinitionDto.getSourceResponseFileData());
        		}
        		responseObject = (responseObject.length() == 1 && responseObject.has("root")) ? responseObject.getJSONObject("root") : responseObject;
        		responseObject = new GenerateJavaObjectFromXMLFile().replaceResponseDataByMapping(responseObject, sourceResFileData, new org.json.JSONObject(serviceDefinitionDto.getResMapping()));
        		 xmlToJsonResponse = responseObject.toString();
        	} else {
            	String responseTemplateName = serviceDefinitionDto.getSourceResponseFileName().substring(0, serviceDefinitionDto.getSourceResponseFileName().indexOf(".ftl"));
                xmlToJsonResponse = new GenerateJavaObjectFromXMLFile().processXmlResponseToJson(templatePath, responseTemplateName, updatedResponse );
        	}
	        
        } else {
            xmlToJsonResponse =  response.getBody().toString();
        }
		
		mainResponse = new ResponseEntity<Object>(xmlToJsonResponse, headers, HttpStatus.valueOf(200/* response.getStatusCode().value() */));
		return mainResponse;
    }   
	
    private String updateKeys( String input ) throws Exception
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
    
    @SuppressWarnings("unchecked")
	private JSONObject getTemplateFileNames(ServiceDefinitionDTO serviceDefinitionDto)
    {
        JSONObject fileNames= new JSONObject();
        //logger.info ("Template Source ResponseFile name" + serviceDefinitionDto.getSourceResponseFileName());

        String destinationFtlName = serviceDefinitionDto.getDestinationRequestFileName();
        String destinationFtlName1 = destinationFtlName.substring(0,destinationFtlName.indexOf(".ftl"));
        
        String sourceFtlName = "";
        String sourceFtlName1 = "";
        if(serviceDefinitionDto.getSourceResponseFileName()!=null && serviceDefinitionDto.getSourceResponseFileName().length() >0 ) {
            sourceFtlName = serviceDefinitionDto.getSourceResponseFileName();
            sourceFtlName1 = sourceFtlName.substring(0,sourceFtlName.indexOf(".ftl"));
        }
        
        logger.info ("destinationFtlName == {}", destinationFtlName);
        logger.info ("sourceFtlName == {}", sourceFtlName);

        String default_templatePath = env.getProperty("templatepath");
        String configurator_templatepath = env.getProperty("configurator_templatepath");
        String serviceVersion = String.valueOf(serviceDefinitionDto.getVersion());

        logger.info("Template file path == {} ", configurator_templatepath + serviceDefinitionDto.getServiceName() + "_"+ serviceVersion + "\\" + serviceDefinitionDto.getAppOperationName() + "\\" + destinationFtlName1);
        File tempFile = new File(configurator_templatepath + serviceDefinitionDto.getServiceName() + "_" + serviceVersion + File.separator + serviceDefinitionDto.getAppOperationName() + File.separator + destinationFtlName1 + ".ftl");
        boolean isExistsTemplateFile = tempFile.exists();
        //logger.info ("isExistsTemplateFile == " + isExistsTemplateFile);
        String templateName = "";
        String responseTemplateName = "";
        String templatePath = "";
        if (isExistsTemplateFile) {
            templateName = destinationFtlName1;
            templatePath = configurator_templatepath + serviceDefinitionDto.getServiceName() + "_" + serviceVersion + File.separator + serviceDefinitionDto.getAppOperationName() + File.separator;
            responseTemplateName=sourceFtlName1;
            fileNames.put("templateName",templateName);
            fileNames.put("templatePath",templatePath);
            fileNames.put("responseTemplateName",responseTemplateName);
        } else {
            templateName = "json2xml";
            templatePath = default_templatePath;
            responseTemplateName = "xml2json";
            fileNames.put("templateName",templateName);
            fileNames.put("templatePath",templatePath);
            fileNames.put("responseTemplateName",responseTemplateName);
        }
        return fileNames;
    }

	public String finacleServiceClient(String payloadBody, ServiceDefinitionDTO serviceDefinitionDto, String fullPayload, AuditTrail auditTrail)
			throws Exception {
		String response = null;
        String finalResponse = null;

        JSONParser jsonParser = new JSONParser();
        JSONObject reqHeaders = (JSONObject) jsonParser.parse(serviceDefinitionDto.getHttpHeader());
        String str="";
        String responseTemplateName = "";
        String templatePath = "";

        if(serviceDefinitionDto.getDestinationRequestFileName()!=null && serviceDefinitionDto.getDestinationRequestFileName().length()>0) {
            JSONObject fileNames= getTemplateFileNames(serviceDefinitionDto);
            String templateName = fileNames.get("templateName").toString();
            templatePath = fileNames.get("templatePath").toString();
            responseTemplateName = fileNames.get("responseTemplateName").toString();

            str = new GenerateJavaObjectFromXMLFile().process1(templatePath, templateName, fullPayload, reqHeaders, serviceDefinitionDto);
        } else {
            str = payloadBody;
        }
        
        logger.info ("jsonMapping.getContentType() ------  {}", serviceDefinitionDto.getContentType());
        logger.info ("DestinationRequest ------  {}", str);
        
        if( serviceDefinitionDto != null )
        {
            response = destinationService.execute( serviceDefinitionDto, str, auditTrail);
            finalResponse = response;
        }

        logger.info ("response ----------------------------- " );
        logger.info (response);
        
        if(serviceDefinitionDto.getSourceResponseFileName() !=null && serviceDefinitionDto.getSourceResponseFileName().length()>0) {
            org.json.JSONObject responseObject = XML.toJSONObject( response );
            String updatedResponse = updateKeys( responseObject.toString() );
            //logger.info ("After Response -- {}", updatedResponse);
            String xmlToJsonResponse = new GenerateJavaObjectFromXMLFile().processXmlResponseToJson(templatePath, responseTemplateName, updatedResponse );
            //logger.info( "After applying to json = {}", xmlToJsonResponse );
        	finalResponse = xmlToJsonResponse;
		} else {
			finalResponse =  response;
        }
        return finalResponse;
    }

	private String updateFieldDataRequest(String prePostSetdata, String payload, String type, JSONParser parser)
			throws ParseException {
		
		String validationKey = null;
		String fieldName = null;
		String value = null;
		if (StringUtils.isNoneBlank(prePostSetdata, payload, type)) {
			JSONArray prePostjson = (JSONArray) parser.parse(prePostSetdata);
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

							fieldName = "\"" + fieldName + "\":";
							String fieldMapping = StringUtils.substringBetween(StringUtils.substringAfter(payload, fieldName), "\"");
							if (validationKey.equalsIgnoreCase("PREFIX")) {
								updatedFieldMapping = value + fieldMapping;
							} else if (validationKey.equalsIgnoreCase("SUFFIX")) {
								updatedFieldMapping = fieldMapping + value;
							}
							fieldMapping = fieldName + " \"" + fieldMapping + "\"";
							updatedFieldMapping = fieldName + " \"" + updatedFieldMapping + "\"";

							payload = payload.replace(fieldMapping, updatedFieldMapping);
						}
					}
				}
			}
		}
		return payload;
	}
	

	private String updateFieldDataResponse(String prePostSetdata, String payload, String type, JSONParser parser)
			throws ParseException {
		
		String validationKey = null;
		String fieldName = null;
		String value = null;
		if (StringUtils.isNoneBlank(prePostSetdata, payload, type)) {
			JSONArray prePostjson = (JSONArray) parser.parse(prePostSetdata);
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

							fieldName = "\"" + fieldName + "\":";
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

	public ServiceDefinitionDTO prepareDataObject(@Param("serviceName") String serviceName,
			@Param("operationName") String operationName, @Param("version") Double version, List<Object[]> results,
			AuditTrail audit) {
		ServiceDefinitionDTO srviceDefinitionDTO =null;
        Map<String, String> staticPropertyMap =findAllStaticProperties();

		try {
			if (results != null && !results.isEmpty()) {
				for (Object[] result : results) {
					srviceDefinitionDTO = new ServiceDefinitionDTO();
					srviceDefinitionDTO.setServiceName(serviceName);
					srviceDefinitionDTO.setAppOperationName(operationName);
					srviceDefinitionDTO.setVersion(version);
					srviceDefinitionDTO.setServiceID(result[0] != null ? (String) result[0] : null);
					srviceDefinitionDTO.setBackendSystem(result[1] != null ? ((SystemType) result[1]).value() : null);
					srviceDefinitionDTO.setOperationID(result[2] != null ? (String) result[2] : null);
					srviceDefinitionDTO.setPrePostSetdata(result[3] != null ? (String) result[3] : null);
					srviceDefinitionDTO.setHttpHeader(result[4] != null ? (String) result[4] : null);
					srviceDefinitionDTO.setHttpMethod(result[5] != null ? (String) result[5] : null);
					srviceDefinitionDTO.setDestinationRequestFileName(result[6] != null ? (String) result[6] : null);
					srviceDefinitionDTO.setSourceResponseFileName(result[7] != null ? (String) result[7] : null);
					srviceDefinitionDTO.setAuthenticationScheme(result[8] != null ? (String) result[8] : null);
					srviceDefinitionDTO.setUserId(result[9] != null ? (String) result[9] : null);
					srviceDefinitionDTO.setPassword(result[10] != null ? (String) result[10] : null);
					srviceDefinitionDTO.setContentType(result[11] != null ? (String) result[11] : null);
					srviceDefinitionDTO.setServiceUrl(result[12] != null ? (String) result[12] : null);
					srviceDefinitionDTO.setDrServiceUrl( result[13] != null ? (String) result[13] : null );
					srviceDefinitionDTO.setDrTokenURL( result[14] != null ? (String) result[14] : null );
					srviceDefinitionDTO.setEnableDRURL(result[15] != null ? (String) result[15] : null );
					srviceDefinitionDTO.setPathParams( result[16] != null ? (String) result[16] : null );
					srviceDefinitionDTO.setQueryParams( result[17] != null ? (String) result[17] : null );
					srviceDefinitionDTO.setUserId( result[18] != null ? (String) result[18] : null );
					srviceDefinitionDTO.setPassword( result[19] != null ? (String) result[19] : null );
					srviceDefinitionDTO.setAuthenticationScheme( result[20] != null ? (String) result[20] : null );
					srviceDefinitionDTO.setDrStatus( result[21] != null ? (String) result[21] : null );
					srviceDefinitionDTO.setManualMapping( result[22] != null ? (Boolean) result[22] : null );
					srviceDefinitionDTO.setSourceRequestFileData( result[23] != null ? (String) result[23] : null );
					srviceDefinitionDTO.setSourceResponseFileData( result[24] != null ? (String) result[24] : null );
					srviceDefinitionDTO.setDestinationRequestFileData( result[25] != null ? (String) result[25] : null );
					srviceDefinitionDTO.setDestinationResponseFileData( result[26] != null ? (String) result[26] : null );
					srviceDefinitionDTO.setReqMapping( result[27] != null ? (String) result[27] : null );
					srviceDefinitionDTO.setResMapping( result[28] != null ? (String) result[28] : null );
					srviceDefinitionDTO.setInputFormatType( result[29] != null ? (String) result[29] : null );
					srviceDefinitionDTO.setDbParams( result[30] != null ? (String) result[30] : null );

					getSoapURIDetails(srviceDefinitionDTO.getPrePostSetdata(), srviceDefinitionDTO);
					if (staticPropertyMap.get("PROXY_ENABLED") != null && "Y".equals(staticPropertyMap.get("PROXY_ENABLED"))) {
						srviceDefinitionDTO.setProxyEnabledStatus(getProxyStatus(srviceDefinitionDTO.getPrePostSetdata(), "USE_PROXY"));
					}
	                if(staticPropertyMap.get("PROXY_IP") !=null ) {
	                	srviceDefinitionDTO.setProxyIP(staticPropertyMap.get("PROXY_IP"));
	                }
	                if(staticPropertyMap.get("PROXY_PORT") !=null ) {
	                	srviceDefinitionDTO.setProxyPort( Integer.parseInt(staticPropertyMap.get("PROXY_PORT")) );
	                }
	                
					audit.setDrUrlEnabledStatus("NO");
	                if ("Y".equals(srviceDefinitionDTO.getDrStatus())) {
						if (srviceDefinitionDTO.getDrServiceUrl() != null && srviceDefinitionDTO.getDrServiceUrl().length() > 0) {
				            audit.setDrUrlEnabledStatus("YES");
				            srviceDefinitionDTO.setServiceUrl(srviceDefinitionDTO.getDrServiceUrl());
						} else {
				            audit.setDrUrlEnabledStatus("DR Service Enabled but URL is empty");
						}
					} else {
						if ("Y".equals(srviceDefinitionDTO.getEnableDRURL())) {
							if (srviceDefinitionDTO.getDrServiceUrl() != null && srviceDefinitionDTO.getDrServiceUrl().length() > 0) {
					            audit.setDrUrlEnabledStatus("YES");
					            srviceDefinitionDTO.setServiceUrl(srviceDefinitionDTO.getDrServiceUrl());
							} else {
					            audit.setDrUrlEnabledStatus("DR Service Enabled but URL is empty");
							}
						}
					}
					srviceDefinitionDTO.setSslValidationStatus(getSSLValidation(srviceDefinitionDTO.getPrePostSetdata(), "DISABLE_SSL"));
				}
			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
		return srviceDefinitionDTO;
	}
	
	public Map<String, String> findAllStaticProperties()
	{
		Map<String, String> staticPropertyMap = new HashMap<>();
		try {

			List<Object[]> results = staticPropertyRepository.fetchPropertyDetails();
			Iterator itr = results.iterator();
			while (itr.hasNext()) {

				Object result[] = (Object[]) itr.next();
				staticPropertyMap.put((result[0] != null ? (String) result[0] : null), (result[1] != null ? (String) result[1] : null));

			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
		return staticPropertyMap;
	}

	public void setQueryPathParams(ServiceDefinitionDTO srviceDefinitionDTO, JSONObject fullPayload)
	{
		String newServiceUrl = "";
		try {
			String serviceUrl = srviceDefinitionDTO.getServiceUrl();

			JSONParser jsonParser = new JSONParser();

			JSONObject pathParams = new JSONObject();
			JSONObject queryParams = new JSONObject();

			if (srviceDefinitionDTO.getQueryParams() != null && srviceDefinitionDTO.getQueryParams().length() > 0) {
				queryParams = (JSONObject) jsonParser.parse(srviceDefinitionDTO.getQueryParams());
			}
			if (srviceDefinitionDTO.getPathParams() != null && srviceDefinitionDTO.getPathParams().length() > 0) {
				pathParams = (JSONObject) jsonParser.parse(srviceDefinitionDTO.getPathParams());
			}

			if (serviceUrl.contains("{") && serviceUrl.contains("}") && pathParams != null && pathParams.keySet().size() > 0) {
				for (Object key : pathParams.keySet()) {
					serviceUrl = serviceUrl.replace('{' + key.toString() + '}', URLEncoder.encode(fullPayload.get(key).toString(), "UTF-8"));
				}
			}
			if (queryParams != null && queryParams.keySet().size() > 0) {

				if (!serviceUrl.endsWith("?")) {
					serviceUrl = serviceUrl + '?';
				}
				String qParams = "";
				for (Object key : queryParams.keySet()) {
					qParams = qParams + key.toString() + '=' + URLEncoder.encode(fullPayload.get(key).toString()) + '&';
				}
				qParams = qParams.substring(0, qParams.length() - 1);
				serviceUrl = serviceUrl + qParams;
			}
			newServiceUrl = serviceUrl;
		} catch (Exception e) {
			newServiceUrl = srviceDefinitionDTO.getServiceUrl();
		}
		srviceDefinitionDTO.setServiceUrl(newServiceUrl);
	}	
	
	private String getProxyStatus(String prePostSetdata, String type) {

		JSONParser jsonParser = new JSONParser();
		String resp = "N";
		try {

			if (StringUtils.isNoneBlank(prePostSetdata, type)) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							resp = "Y";
						}
					}
				}
			}
		} catch (ParseException e) {
			resp = "N";
		}
		return resp;
	}

	private ServiceDefinitionDTO getSoapURIDetails(String prePostSetdata, ServiceDefinitionDTO srviceDefinitionDTO) {

		JSONParser jsonParser = new JSONParser();
		try {

			JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
			if (prePostjson != null) {

				for (Object info : prePostjson) {
					JSONObject json = (JSONObject) info;
					if (json.containsValue("APPEND_PREFIX")) {
						String value = json.get("value").toString();
						srviceDefinitionDTO.setPrefixValue(value);
					}
					if (json.containsValue("xmlns_NameSpace_1")) {
						String fieldName = json.get("fieldName").toString();
						String value = json.get("value").toString();
						srviceDefinitionDTO.setUri1(value);
						srviceDefinitionDTO.setPrefix1(fieldName);
					}
					if (json.containsValue("xmlns_NameSpace_2")) {
						String fieldName = json.get("fieldName").toString();
						String value = json.get("value").toString();
						srviceDefinitionDTO.setUri2(value);
						srviceDefinitionDTO.setPrefix2(fieldName);
					}
				}
			}
		} catch (ParseException e) {
		}
		return srviceDefinitionDTO;
	}
	public Object retrieveSoapBodyOnly(String prePostSetdata, String type, String response) {

		JSONParser jsonParser = new JSONParser();
		String resp = "N";
		String newResponse = response;
		try {

			if (StringUtils.isNoneBlank(prePostSetdata, type)) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							resp = "Y";
						}
					}
				}
			}
			
			if ("Y".equals(resp)) {
				StringWriter stringResult = new StringWriter();

				SOAPMessage message = MessageFactory.newInstance().createMessage(null, new ByteArrayInputStream(response.getBytes()));
				DOMSource source = new DOMSource(message.getSOAPBody().extractContentAsDocument());
				TransformerFactory.newInstance().newTransformer().transform(source, new StreamResult(stringResult));

				newResponse = stringResult.toString();
				newResponse = newResponse.replaceAll("\\<\\?xml(.+?)\\?\\>", "").trim();
			}
    		
		} catch ( Exception e) {
			 newResponse = response;
		}
		return newResponse;
	}
	
	
	private String getSSLValidation (String prePostSetdata, String type) {

		JSONParser jsonParser = new JSONParser();
		String resp = "N";
		try {

			if (StringUtils.isNoneBlank(prePostSetdata, type)) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							resp = "Y";
						}
					}
				}
			}
		} catch (ParseException e) {
			resp = "N";
		}
		return resp;
	}
	
	public List<IPWhitelistEntity> existsByIP(String ipAddress)
	{
		List<IPWhitelistEntity> list = new ArrayList<>();
		try {

			List<Object[]> results = ipWhitelistRepository.fetchIPDetails(ipAddress);
			Iterator itr = results.iterator();
			while (itr.hasNext()) {
				IPWhitelistEntity ipwhitelistEntity = new IPWhitelistEntity();
				Object result[] = (Object[]) itr.next();
				ipwhitelistEntity.setId(result[0] != null ? (Integer) result[0] : null);
				ipwhitelistEntity.setChannelId(result[1] != null ? (String) result[1] : null);
				ipwhitelistEntity.setServiceId( result[2] != null ? (String) result[2] : null);
				ipwhitelistEntity.setOperationId( result[3] != null ? (String) result[3] : null);
				ipwhitelistEntity.setBasicAuthId( result[4] != null ? (Integer) result[4] : null);
				ipwhitelistEntity.setIpDetails( result[5] != null ? (String) result[5] : null);
				list.add(ipwhitelistEntity);
			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
		return list;
	}

	public String manipulateSOAPRequest(String payloadBody, ServiceDefinitionDTO serviceDefinitionDto) throws Exception {
		String request="";
		try {
			
			MessageFactory messageFactory = MessageFactory.newInstance();
			SOAPMessage soapMessage = messageFactory.createMessage();
			SOAPPart soapPart = soapMessage.getSOAPPart();

			// SOAP Envelope
			SOAPEnvelope soapEnvelope = soapPart.getEnvelope();
			soapEnvelope.setPrefix(serviceDefinitionDto.getPrefix1());
			soapEnvelope.addNamespaceDeclaration(serviceDefinitionDto.getPrefix2(), serviceDefinitionDto.getUri2());
			soapMessage.getSOAPHeader().setPrefix(serviceDefinitionDto.getPrefix1());

			// SOAP Body
			SOAPBody soapBody = soapEnvelope.getBody();
			soapBody.setPrefix(serviceDefinitionDto.getPrefix1());

			Document xmlDoc = convertString(payloadBody);
			if (serviceDefinitionDto.getPrefixValue() !=null && serviceDefinitionDto.getPrefixValue() .length()>0) {
				SOAPElement firstChild = soapBody.addChildElement(xmlDoc.getFirstChild().getLocalName(), serviceDefinitionDto.getPrefixValue());
				convertToReq(xmlDoc.getFirstChild(), firstChild, serviceDefinitionDto.getPrefixValue());
			}else {
				soapBody.addDocument(xmlDoc);
			}
			ByteArrayOutputStream baos = new ByteArrayOutputStream();
			soapMessage.writeTo(baos);
			request = new String(baos.toByteArray());
		} catch (Exception e) {
			e.printStackTrace();
			request=payloadBody;
		}
		return request;
	}
	
	private static void convertToReq(Node dom, SOAPElement ele, String prefix) {
		try {
			if (dom.hasChildNodes()) {
				NodeList nodeList = dom.getChildNodes();
				for (int i = 0; i < nodeList.getLength(); i++) {
					Node x = nodeList.item(i);
					if (x.hasChildNodes()) {
						SOAPElement sNode = ele.addChildElement(x.getLocalName(), prefix);
						if (x.getChildNodes().getLength() == 1 && x.getFirstChild() instanceof Text) {
							sNode.setNodeValue(x.getNodeValue());
							sNode.setTextContent(x.getTextContent());
						} else if (x.getChildNodes().getLength() >= 1) {
							convertToReq(x, sNode, prefix);
						}
					} else {
						if (!(x instanceof Text)) {
							SOAPElement sNode = ele.addChildElement(x.getLocalName(), prefix);
							if (x.getChildNodes().getLength() == 1 && x.getFirstChild() instanceof Text) {
								sNode.setNodeValue(x.getNodeValue());
								sNode.setTextContent(x.getTextContent());
							}
						}
					}
				}
			}
		} catch (DOMException e) {
			e.printStackTrace();
		} catch (SOAPException e) {
			e.printStackTrace();
		}
	}

	private static Document convertString(String xmlStr) {
		try {
			SAXParserFactory spf = SAXParserFactory.newInstance();
			spf.setNamespaceAware(true);
			final SAXParser saxParser = spf.newSAXParser();
			final SAXSource saxSource = new SAXSource(saxParser.getXMLReader(),
					new InputSource(new StringReader(xmlStr)));

			final Transformer transformer = TransformerFactory.newInstance().newTransformer();
			final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
			final DOMResult result = new DOMResult(document);
			transformer.transform(saxSource, result);
			return (Document) result.getNode();
		} catch (TransformerConfigurationException e) {
			e.printStackTrace();
		} catch (ParserConfigurationException e) {
			e.printStackTrace();
		} catch (SAXException e) {
			e.printStackTrace();
		} catch (TransformerFactoryConfigurationError e) {
			e.printStackTrace();
		} catch (TransformerException e) {
			e.printStackTrace();
		}
		return null;
	}
	
}
