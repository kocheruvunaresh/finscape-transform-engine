package com.finscape.dbadapter.controller;

import java.io.File;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.http.HttpServletRequest;

import org.json.XML;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.google.gson.JsonObject;
import com.finscape.dbadapter.audit.AuditUtils;
import com.finscape.dbadapter.freemarker.TemplateManager;
import com.finscape.dbadapter.service.DatabaseAdapterService;
import com.finscape.dbadapter.service.RateLimiter;
import com.finscape.dbadapter.utils.CommonUtil;
import com.finscape.commonlib.dto.ChannelOperationDTO;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.DatabaseDetails;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.Pagination;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.model.StatusType;
import com.finscape.commonlib.repository.AuditRepository;
import com.finscape.commonlib.repository.DatabaseDetailRepository;
import com.finscape.commonlib.utils.AESEncryption;

import io.github.bucket4j.Bucket;

@RestController
@CrossOrigin
public class APIManagerController {

    Logger logger = LoggerFactory.getLogger(APIManagerController.class);

    @Autowired
    private DatabaseAdapterService databaseAdapterService;

    @Autowired
    private DatabaseDetailRepository databaseDetailRepository;
    
    @Autowired
    private AuditRepository auditRepository;

    @Autowired
    private AuditUtils auditUtils;
    
	@Autowired
	private CommonUtil commonUtil;
	
	@Value("${templateFilePath}")
	private String templateFilePath;
	
	@Autowired
	RateLimiter rateLimiter;
    
    @PostMapping("/execute/{serviceName}/{operationName}/{version}")
	public ResponseEntity<Object> executePost(			
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payloadStr,
            @RequestParam(required = false) Map<String,String> allRequestParams,
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            HttpServletRequest request) throws Exception {
    	
        ResponseEntity< Object > responseEntity = null;
		AuditTrail audit = new AuditTrail();
    	try {
			String returnObj = null;
			String responseType = "JSON";
			Pagination pagination1 = new Pagination();
			
			String payloadTransaction = "";
			JsonObject json= new JsonObject ();
			if ( payloadStr.isPresent() )
			{
				payloadTransaction = payloadStr.get();
				json = commonUtil.convertPayloadAsJSONObject( payloadTransaction);
			}
			
			if (json.get("pagination") != null && json.get("pagination").toString() != null && json.get("pagination").toString().equalsIgnoreCase("true")) {
			    int startIndex=0;
			    int numberOfRecords=0;
			    if(json.get("startIndex") != null){
			        startIndex = Integer.valueOf(json.get("startIndex").toString());
			    }
			    if(json.get("numberOfRecords") != null){
			         numberOfRecords = Integer.valueOf(json.get("numberOfRecords").toString());
			    }
			    pagination1.setFromPage(numberOfRecords);
			    pagination1.setToPage(startIndex);
			    pagination1.setIsPaginationRequired("true");
			} else {
			    pagination1.setFromPage(0);
			    pagination1.setToPage(1);
			    pagination1.setIsPaginationRequired("false");
			}
			
			audit.setLastModifiedDate( new Date() );
			audit.setSourceRequestDate( new Date() );
			auditUtils.extractDataFromHeaders( request, audit );
			audit.setCreatedBy("JSON2DB");
			audit.setCreatedDate( new Date() );
			audit.setLastModifiedBy("JSON2DB");
			auditUtils.auditPayloadHeaders( json, audit );
			
			if (subscriptionKey.isPresent()) {
				ResponseEntity<Object> subscriptionResponseEntity = validateSubscriptionKey(audit, subscriptionKey.get(), serviceName, version, operationName);
				if (subscriptionResponseEntity != null) {
					if (subscriptionResponseEntity.getStatusCode() == HttpStatus.BAD_REQUEST) {
						return subscriptionResponseEntity;
					}
					if (subscriptionResponseEntity.getStatusCode() == HttpStatus.FORBIDDEN) {
						return subscriptionResponseEntity;
					}
					if (subscriptionResponseEntity.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
						return subscriptionResponseEntity;
					}
				}
			}

			audit.setSourceRequest(payloadTransaction);
			Long apiStart = System.nanoTime();
			        
			audit.setOperationName( operationName );
			audit.setApiId( operationName );
			audit.setServiceName( serviceName );
			
			List< Object[] > serviceDefinitionObj = databaseAdapterService.retrieveDBAdapterServiceDetails(serviceName, operationName, Double.valueOf( version ) );
            if( serviceDefinitionObj != null && serviceDefinitionObj.size()>0) 
            {
			ServiceDefinitionDTO serviceDefinitionDto  = prepareDataObject( serviceName, operationName, Double.valueOf( version ), serviceDefinitionObj );

			if (serviceDefinitionDto.getQuery().toLowerCase().contains("insert into")) {
				pagination1.setOperationType("insert");
			} else if (serviceDefinitionDto.getQuery().toLowerCase().contains("update")) {
				pagination1.setOperationType("update");
			} else {
				pagination1.setOperationType("select");
				if (json.get("operationType") != null && json.get("operationType").toString() != null) {
					pagination1.setOperationType(json.get("operationType").getAsString());
				}
			}
			
			if (serviceDefinitionDto != null)
			{
				audit.setServiceID( serviceDefinitionDto.getServiceID() );
				audit.setOperationID( serviceDefinitionDto.getOperationID() );
		    	TemplateManager templateManager = new TemplateManager();
	            String path = templateFilePath+ File.separator + serviceName + "_" + version + File.separator + operationName;
	        	logger.info("templateFilePath = {} ", path);
	            templateManager.setTemplateDirectory( path );
				try {
					String ftlFileName = serviceDefinitionDto.getDestinationRequestFileName();
		            if((ftlFileName != null && ftlFileName.length()>0 )) {
	                    logger.info( "Source request = {} ", json.toString() );
	                    String destinationRequest = databaseAdapterService.mapRequestFtl(json.toString(), ftlFileName, templateManager, serviceDefinitionDto);
	                    logger.info( "Destination request = {} ", destinationRequest);
						returnObj = databaseAdapterService.processRequest(pagination1, destinationRequest, serviceDefinitionDto, audit);

					} else {
						returnObj = databaseAdapterService.processRequest(pagination1, json.toString(), serviceDefinitionDto, audit);
					}
				} catch (Exception e) {
					e.printStackTrace();
				}
			    audit.setStatus("SUCCESS");
			    audit.setStatusDescription("200 OK");
			}
			else
			{
				responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}",new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
			}
			Long apiEnd = System.nanoTime();
			long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEnd - apiStart );
			audit.setApiTime( apiTime );
            logger.info( "Execution took {} ms", apiTime );

			logger.info("service=== {}", returnObj.toString());
			
			HttpHeaders headers = new HttpHeaders();

			//System.out.println("SourceRequestFileName == "+ serviceDefinitionDto.getSourceRequestFileName());
			//System.out.println("DestinationRequestFileName == "+ serviceDefinitionDto.getDestinationRequestFileName());
			//System.out.println("SourceResponseFileName == "+ serviceDefinitionDto.getSourceResponseFileName());
			//System.out.println("DestinationResponseFileName == "+ serviceDefinitionDto.getDestinationResponseFileName());
			
			String rootElementName =  databaseAdapterService.processBusinessLogic(serviceDefinitionDto.getPrePostSetdata(), "Root_Element");
			String childElementName = databaseAdapterService.processBusinessLogic(serviceDefinitionDto.getPrePostSetdata(), "Child_Element");
			responseType = databaseAdapterService.processBusinessLogic(serviceDefinitionDto.getPrePostSetdata(), "Response_Type");
			boolean dsplayAsSingleRowFlag = databaseAdapterService.checkDisplayStatus(serviceDefinitionDto.getPrePostSetdata(), "Return_Only_SingleRow");
			boolean returnOnlyResponse = databaseAdapterService.checkDisplayStatus(serviceDefinitionDto.getPrePostSetdata(), "Return_Only_Response");
			
			if(responseType!=null && responseType.length()>0) {
			} else {
			    responseType = "JSON";
				headers.set("Content-Type", "application/json");
			}
			 
			JSONParser jsonParser = new JSONParser();
			
			if (serviceDefinitionDto.getSourceResponseFileName() != null && serviceDefinitionDto.getSourceResponseFileName().length() > 0) {
				
				TemplateManager templateManager = new TemplateManager();
				String path = templateFilePath + File.separator + serviceName + "_" + version + File.separator + operationName;
				logger.info("templateFilePath = {} ", path);
				templateManager.setTemplateDirectory(path);
				JSONObject respJsonObj = new JSONObject();
				respJsonObj.put("response", (JSONArray) jsonParser.parse(returnObj.toString()));

				if (dsplayAsSingleRowFlag) {

					JSONObject respJsonObj1 = new JSONObject();
					JSONArray dbRespObjList = (JSONArray) jsonParser.parse(returnObj.toString());
					for (Object dbRespObj : dbRespObjList) {
						if (rootElementName != null && rootElementName.length() > 0) {
							respJsonObj1.put(rootElementName, (JSONObject) dbRespObj);
						} else {
							respJsonObj1 = (JSONObject) dbRespObj;
						}
						break;
					}
					respJsonObj = (JSONObject) jsonParser.parse(respJsonObj1.toString());
				}
				logger.info("respJsonObj before applying template = {} ", respJsonObj.toString());
				String sourceResponse = commonUtil.applyFtl(respJsonObj.toString(), serviceDefinitionDto.getSourceResponseFileName(), templateManager);
				responseEntity = new ResponseEntity<>(sourceResponse, headers, HttpStatus.OK);
			} else if (returnOnlyResponse) {
				headers.set("Content-Type", "text/xml");
				StringBuilder result =  new StringBuilder();
				JSONObject respJsonObj = new JSONObject();
				JSONArray dbRespObjList = (JSONArray) jsonParser.parse(returnObj.toString());
				for (Object dbRespObj : dbRespObjList) {
					respJsonObj = (JSONObject) dbRespObj;
					for (Object key3 : respJsonObj.keySet()) {
						String keyStr3 = (String) key3;
						if(respJsonObj.get(keyStr3) !=null ) {
							result.append(respJsonObj.get(keyStr3).toString()+"\n");
						}
					}
				}
				responseEntity = new ResponseEntity<>(result, headers, HttpStatus.OK);
			} else {
				if ("XML".equals(responseType)) {
			        headers.set("Content-Type", "text/xml");
					
					org.json.JSONObject respJsonObj = new org.json.JSONObject();
					JSONArray dbRespObjList = (JSONArray) jsonParser.parse(returnObj.toString());
					if (childElementName == null || childElementName.length() == 0) {
						childElementName = "DATA";
					}
					if (rootElementName == null || rootElementName.length() == 0) {
						rootElementName = "RESPONSE";
					}
					if (dsplayAsSingleRowFlag) {

						headers.set("Content-Type", "text/xml");
						JSONObject respJsonObj1 = new JSONObject();
						JSONArray dbRespObjList11 = (JSONArray) jsonParser.parse(returnObj.toString());
						for (Object dbRespObj : dbRespObjList11) {
							respJsonObj1 = (JSONObject) dbRespObj;
						}
						respJsonObj.put(rootElementName, respJsonObj1);
						returnObj = XML.toString(respJsonObj);
						logger.info("RESPONSE == " + returnObj);
						responseEntity =  new ResponseEntity<>(returnObj, headers, HttpStatus.OK);
					} else {
						respJsonObj.put(childElementName, dbRespObjList);
						String xml="";
						if (rootElementName != null &&rootElementName.length() > 0) {
							xml = "<" + rootElementName + ">" + XML.toString(respJsonObj) + "</" + rootElementName + ">";
						} else {
							xml = XML.toString(respJsonObj);
						}
						returnObj = xml;
						logger.info("RESPONSE == " + xml);
						responseEntity = new ResponseEntity<>(xml, headers, HttpStatus.OK);
					}
					
				} else {
					headers.set("Content-Type", "application/json");
					
					if (dsplayAsSingleRowFlag) {
						
						JSONObject respJsonObj1 = new JSONObject();
						JSONArray dbRespObjList = (JSONArray) jsonParser.parse(returnObj.toString());
						for (Object dbRespObj : dbRespObjList) {
							if (rootElementName != null && rootElementName.length() > 0) {
								respJsonObj1.put(rootElementName,  (JSONObject) dbRespObj);
							} else {
								respJsonObj1 = (JSONObject) dbRespObj;
							}
							break;
						}
						
						responseEntity = new ResponseEntity<>(respJsonObj1, headers, HttpStatus.OK);
					}
					JSONObject respJsonObj = new JSONObject();
					if (childElementName == null || childElementName.length() == 0) {
						if (rootElementName == null || rootElementName.length() == 0) {
							rootElementName = "response";
						}
					}
						
					respJsonObj.put(rootElementName, (JSONArray) jsonParser.parse(returnObj.toString()));
					logger.info("RESPONSE == " + respJsonObj);
					responseEntity = new ResponseEntity<>(respJsonObj, headers, HttpStatus.OK);
				}
			}
            }else {
            	responseEntity = new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name or Version\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        	logger.info("Source response ==>" + responseEntity.getBody().toString());
    		auditUtils.auditResponseEntity( responseEntity, audit );
		} catch (Exception e) {
			e.printStackTrace();
		}
        logger.info( audit.toString() );
		auditRepository.save(audit);
		return responseEntity;
	}

    /*
    @PostMapping("/execute")
    public ResponseEntity<Object> execute(@RequestHeader("Authorization") Optional<String> authorization,
    		@RequestHeader("SubscriptionKey") Optional<String> subscriptionKey,
    		@RequestBody Optional<String> payloadStr, HttpServletRequest request)
            throws Exception {
        Object returnObj = null;
        AuditTrail audit = new AuditTrail();
        Pagination pagination1 = new Pagination();
        String payloadTransaction = "";
        if (payloadStr.isPresent()) {
            payloadTransaction = payloadStr.get();
        }
        
        String version = "1.1";
        JSONParser parser = new JSONParser();
        JSONObject json = (JSONObject) parser.parse(payloadTransaction);
        if (json.get("pagination") != null && json.get("pagination").toString() != null && json.get("pagination").toString().equalsIgnoreCase("true")) {
            int startIndex=0;
            int numberOfRecords=0;
            if(json.get("startIndex") != null){
                startIndex = Integer.valueOf(json.get("startIndex").toString());
            }
            if(json.get("numberOfRecords") != null){
                 numberOfRecords = Integer.valueOf(json.get("numberOfRecords").toString());
            }
            pagination1.setFromPage(numberOfRecords);
            pagination1.setToPage(startIndex);
            pagination1.setIsPaginationRequired("true");
        }
        if (json.get("operationType") != null && json.get("operationType").toString() != null) {
            pagination1.setOperationType(json.get("operationType").toString());
        }
        
        JSONObject payloadHeaders = (JSONObject) json.get("header");
        try {
            if (payloadHeaders.get("version").toString() != null) {
                version = payloadHeaders.get("version").toString();
            }
        } catch (Exception e) {
            version = "1.1";
		}

        audit.setLastModifiedDate( new Date() );
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setCreatedBy("JSON2DB");
        audit.setCreatedDate( new Date() );
        audit.setLastModifiedBy("JSON2DB");
        auditUtils.auditPayloadHeaders( json, audit );

        audit.setSourceRequest(payloadTransaction);
        Long apiStart = System.nanoTime();
                
        String serviceName = payloadHeaders.get("serviceName").toString();
		String operationName = payloadHeaders.get("operationName").toString();
		audit.setOperationName( operationName );
		audit.setApiId( operationName );
	    audit.setServiceName( serviceName );
		
	    List< Object[] > serviceDefinitionObj = databaseAdapterService.retrieveDBServiceDetails( serviceName, operationName, Double.valueOf( version ) );
        ServiceDefinitionDTO serviceDefinitionDto  = prepareDataObject( serviceName, operationName, Double.valueOf( version ), serviceDefinitionObj );

	    if (serviceDefinitionDto != null)
		{
			audit.setServiceID( serviceDefinitionDto.getServiceID() );
			audit.setOperationID( serviceDefinitionDto.getOperationID() );
			returnObj = databaseAdapterService.processRequest(pagination1, payloadTransaction, serviceDefinitionDto, audit);
	        audit.setSourceResponseDate( new Date() );
	        audit.setSourceResponse( returnObj.toString());
	        audit.setStatus("SUCCESS");
	        audit.setStatusDescription("200 OK");
		}
		else
		{
			return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}",new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}

        auditRepository.save(audit);
        logger.info("service=== {}", returnObj.toString());
        Long apiEnd = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEnd - apiStart );
        audit.setApiTime( apiTime );
        return new ResponseEntity<>(returnObj, new HttpHeaders(), HttpStatus.OK);
    }
    */
    
    @PostMapping(value = "/databaseDetails", produces = MediaType.APPLICATION_XML_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody String saveDetails(@RequestBody DatabaseDetails databaseDetails) {
        databaseDetailRepository.save(databaseDetails);
        return databaseDetails.toString();
    }
    
    private ServiceDefinitionDTO prepareDataObject( String serviceName, String operationName, Double version, List< Object[] > serviceDefinitionObj )
    {
        ServiceDefinitionDTO dto = null;
        String dbPasswordEncoded="";
        try
		{
			Object[] result = serviceDefinitionObj.get(0);
			dto = new ServiceDefinitionDTO();
			dto.setServiceName(serviceName);
			dto.setAppOperationName(operationName);
			dto.setVersion(version);
			dto.setServiceID(result[0] != null ? (String) result[0] : null);
			dto.setStatus(result[1] != null ? ((StatusType) result[1]) : null);
			dto.setServiceType(result[2] != null ? (ServiceType) result[2] : null);
			dto.setOperationID(result[3] != null ? (String) result[3] : null);
			dto.setDatabaseUrl(result[4] != null ? (String) result[4] : null);
			dto.setDatabaseUserName(result[5] != null ? (String) result[5] : null);
			
			dbPasswordEncoded=(result[6] != null ? (String) result[6] : null);
			String decodeTextApiCall = AESEncryption.decodeText(dbPasswordEncoded);
			dto.setDbPassword(decodeTextApiCall);
			
			dto.setDatabaseDriverName(result[7] != null ? (String) result[7] : null);
			dto.setDatabaseType(result[8] != null ? (String) result[8] : null);
			dto.setQuery(result[9] != null ? (String) result[9] : null);
			dto.setPrePostSetdata( result[10] != null ? (String) result[10] : null);
			dto.setSourceRequestFileName( result[11] != null ? (String) result[11] : null);
			dto.setDestinationRequestFileName(result[12] != null ? (String) result[12] : null);
			dto.setSourceResponseFileName( result[13] != null ? (String) result[13] : null);
			dto.setDestinationResponseFileName( result[14] != null ? (String) result[14] : null);
		}
        catch ( Exception e )
        {
            logger.error( "Unable to get services due to :: ", e );
        }
        return dto;
    }

	public ChannelOperationDTO retrieveChannelDetails(String apiKey) {
		List<Object[]> results = databaseAdapterService.retrieveChannelDetails (apiKey);
		ChannelOperationDTO channelOperationDTO = null;
		try {
			if (results != null && !results.isEmpty()) {
				Object[] result = results.get(0);
				channelOperationDTO = new ChannelOperationDTO();
				channelOperationDTO.setChannelName(result[0] != null ? (String) result[0] : null);
				channelOperationDTO.setServiceName(result[1] != null ? (String) result[1] : null);
				channelOperationDTO.setOperationName(result[2] != null ? (String) result[2] : null);
				channelOperationDTO.setVersion(result[3] != null ? String.valueOf(result[3]) : null);
				channelOperationDTO.setExpirationDate(result[4] != null ? (Date) result[4] : null);
				channelOperationDTO.setActive( result[5] != null ? Integer.parseInt(result[5].toString()) : null);
				channelOperationDTO.setIpWhitelistFlag(result[6] != null ? (String) result[6] : null);
				channelOperationDTO.setChannelId(result[7] != null ? (String) result[7] : null);
				channelOperationDTO.setRateLimitType( result[8] != null ? (String) result[8] : null);
				channelOperationDTO.setRequestAPICount( result[9] != null ? Integer.parseInt( result[9].toString()) : null);
			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
		return channelOperationDTO;
	}

	private ResponseEntity<Object> validateSubscriptionKey(AuditTrail audit, String subscriptionKey, String serviceName, String version, String operationName) {
		HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "application/json");
		ChannelOperationDTO channelOperationDTO = retrieveChannelDetails(subscriptionKey);
		logger.info("getIpAddress is == "+audit.getIpAddress());
		
		if (channelOperationDTO != null && channelOperationDTO.getRateLimitType() != null
				&& channelOperationDTO.getRateLimitType().length() > 0
				&& channelOperationDTO.getRequestAPICount() != null
				&& channelOperationDTO.getRequestAPICount() > 0) {

			try {
				Bucket bucket = null;
				if("IP_Address".equals(channelOperationDTO.getRateLimitType())) {
					bucket = rateLimiter.resolveBucket(audit.getIpAddress(), channelOperationDTO.getRequestAPICount());
				} else {
					bucket = rateLimiter.resolveBucket(subscriptionKey, channelOperationDTO.getRequestAPICount());
				}
				if (bucket.tryConsume(1)) {

				} else {
					return new ResponseEntity<>("{\"status\": \"fail\", \"message\": \"Too Many Requests\"}", headers, HttpStatus.TOO_MANY_REQUESTS);
				}
			} catch (Exception e) {
				e.printStackTrace();
				return new ResponseEntity<>("{\"status\": \"fail\", \"message\": \"Error Occurred..!\"}", headers, HttpStatus.INTERNAL_SERVER_ERROR );
			}
		}
		
		if(channelOperationDTO!=null && "Y".equals(channelOperationDTO.getIpWhitelistFlag())) {
			List< Object[] > serviceDefinitionObj = databaseAdapterService.retrieveDBAdapterServiceDetails( serviceName, operationName, Double.valueOf( version ) );
			ServiceDefinitionDTO serviceDefinitionDto  = prepareDataObject( serviceName, operationName, Double.valueOf( version ), serviceDefinitionObj );
			List<IPWhitelistEntity> whitelistList = databaseAdapterService.existsByIP(audit.getIpAddress());
			boolean channelFlag = false;
			boolean serviceFlag = false;
			boolean operationFlag = false;
			for (IPWhitelistEntity whitelistEntity : whitelistList) {
				channelFlag = false;
				serviceFlag = false;
				operationFlag = false;
				if (whitelistEntity != null && whitelistEntity.getId() > 0) {

					if (whitelistEntity.getChannelId() != null && whitelistEntity.getChannelId().length() > 0) {
						channelFlag = false;
						serviceFlag = false;
						operationFlag = false;
						if (channelOperationDTO.getChannelId().equals(whitelistEntity.getChannelId())) {
							channelFlag = true;
							serviceFlag = true;
							operationFlag = true;
						}
					}
					if (whitelistEntity.getServiceId() != null && whitelistEntity.getServiceId().length() > 0) {
						if (whitelistEntity.getChannelId() == null || whitelistEntity.getChannelId().length() == 0) {
							channelFlag = true;
						}
						serviceFlag = false;
						operationFlag = false;
						if (serviceDefinitionDto.getServiceID().equals(whitelistEntity.getServiceId())) {
							serviceFlag = true;
							operationFlag = true;
						}
					}
					
					if (whitelistEntity.getOperationId() != null && whitelistEntity.getOperationId().length() > 0) {
						if (whitelistEntity.getChannelId() == null || whitelistEntity.getChannelId().length() == 0) {
							channelFlag = true;
						}
						if (whitelistEntity.getServiceId() == null || whitelistEntity.getServiceId().length() == 0) {
							serviceFlag = true;
						}
						operationFlag = false;
						if (serviceDefinitionDto.getOperationID().equals(whitelistEntity.getOperationId())) {
							operationFlag = true;
						}
					}

					if(channelFlag && serviceFlag && operationFlag ) {
						break;
					}
				} else {
					return new ResponseEntity<>("{\"status\": \"fail\", \"message\": \"You are not authorized to perform this operation\"}", headers, HttpStatus.FORBIDDEN);
				}
			}
			
			if(channelFlag && serviceFlag && operationFlag ) {
				
			} else {
				return new ResponseEntity<>("{\"status\": \"fail\", \"message\": \"You are not authorized to perform this operation\"}", headers, HttpStatus.FORBIDDEN);
			}
		}
		
		if (channelOperationDTO != null) {
			audit.setChannelName(channelOperationDTO.getChannelName());
			if (serviceName != null && serviceName.equals(channelOperationDTO.getServiceName()) && operationName != null && operationName.equals(channelOperationDTO.getOperationName())) {
				
				if (channelOperationDTO.getActive()== 1) {
					logger.info("API not activated for this channel");
					return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"API not activated for this channel\"}", headers, HttpStatus.BAD_REQUEST);
				} 
				
				// Check validity
				Date expirationDate = getZeroTimeDate(channelOperationDTO.getExpirationDate());
				Date currentDate = getZeroTimeDate(new Date());

				if (currentDate.before(expirationDate) || currentDate.equals(expirationDate)) {
					logger.info("Subscription is valid");
					return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Valid Subscription\"}", headers, HttpStatus.OK);
				} else if (currentDate.after(expirationDate)) {
					logger.warn("Subscription is expired");
					return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Subscription Expired\"}",	headers, HttpStatus.BAD_REQUEST);
				} else {
					return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", headers, HttpStatus.BAD_REQUEST);
				}
			} else {
				return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", headers, HttpStatus.BAD_REQUEST);
			}

		} else {
			return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Invalid Subscription\"}", headers, HttpStatus.BAD_REQUEST);
		}
	}
	
    private Date getZeroTimeDate( Date date )
    {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime( date );
        calendar.set( Calendar.HOUR_OF_DAY, 0 );
        calendar.set( Calendar.MINUTE, 0 );
        calendar.set( Calendar.SECOND, 0 );
        calendar.set( Calendar.MILLISECOND, 0 );
        date = calendar.getTime();
        return date;
    }
    
}
