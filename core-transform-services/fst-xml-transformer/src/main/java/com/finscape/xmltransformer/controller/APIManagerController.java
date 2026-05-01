package com.finscape.xmltransformer.controller;

import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.beanutils.PropertyUtils;
import org.apache.commons.lang3.StringUtils;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.finscape.xmltransformer.audit.service.AuditService;
import com.finscape.xmltransformer.audit.utils.AuditUtils;
import com.finscape.xmltransformer.service.ChannelOperationService;
import com.finscape.xmltransformer.service.JsonXmlService;
import com.finscape.xmltransformer.service.RateLimiter;
import com.finscape.xmltransformer.utils.FeignClientProxy;
import com.finscape.xmltransformer.utils.JsonUtil;
import com.finscape.commonlib.dto.ChannelOperationDTO;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;

import feign.Feign;
import feign.auth.BasicAuthRequestInterceptor;
import io.github.bucket4j.Bucket;
import io.swagger.v3.oas.annotations.Operation;

@RestController
@CrossOrigin
public class APIManagerController {

	Logger logger = LoggerFactory.getLogger(APIManagerController.class);

	@Autowired
	JsonXmlService jsonXmlService;

	@Autowired
    ServiceDefinitionRepository repository;
    
    @Autowired
    private ChannelOperationService channelOperationService;
    
    @Autowired
    private AuditUtils auditUtils;
    
    @Autowired
    private AuditService auditService;

	@Autowired
	RateLimiter rateLimiter;
	
    @PostMapping("/execute/{serviceName}/{operationName}/{version}")
    @Operation
	public ResponseEntity<Object> executePost(			
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payload,
            @RequestParam(required = false) Map<String,String> allRequestParams,
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            HttpServletRequest request) throws Exception {

	    ResponseEntity< Object > responseEntity = null;
	    Long apiStartTime =  System.nanoTime();
	    
	    AuditTrail audit = new AuditTrail();
	    audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2XML.toString() );
        
        if (subscriptionKey.isPresent()) {
			logger.info("Subscription is valid");
			ResponseEntity<Object> subscriptionResponseEntity = validateSubscriptionKey(audit, subscriptionKey.get(), serviceName, Double.valueOf(version), operationName);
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
        String payLoad =  "";

		Object returnObj = null;
		try
        {
			
    		List<Object[]> dataObject = repository.retrieveXMLAdapterServiceDetails( serviceName, operationName, Double.valueOf(version) );
    		ServiceDefinitionDTO serviceDefinitionDto  = jsonXmlService.prepareDataObject( serviceName, operationName, Double.valueOf(version), dataObject, audit );

            String payloadTransaction = "";
            if (payload.isPresent()) {
            	payloadTransaction = payload.get();
            }
            audit.setSourceRequest( payloadTransaction );

            JSONParser parser = new JSONParser();
            JSONObject json=new JSONObject();
			try {
				json = (JSONObject) parser.parse(payloadTransaction);
				if (json.containsKey("content")) {
	            	json = (JSONObject) json.get("content");
	            	payloadTransaction = json.toString();
	            }
	            if( allRequestParams!=null && allRequestParams.size()>0 )
	            {
	            	 for (Map.Entry<String,String> entry : allRequestParams.entrySet()) {
	                     json.put(entry.getKey(), entry.getValue());
	            	 }
	            }
	            if (serviceDefinitionDto.getDbParams() != null && serviceDefinitionDto.getDbParams().length() > 0) {
					JSONObject dbParamsJson = (JSONObject) parser.parse(serviceDefinitionDto.getDbParams());
					if (dbParamsJson != null && dbParamsJson.keySet().size() > 0) {
						for (Object key : dbParamsJson.keySet()) {
							json.put(key.toString(), dbParamsJson.get(key.toString()).toString());
						}
		            	payloadTransaction = json.toString();
					}
				}
	            
	            payLoad =  json.toString();
			} catch (Exception e) {
				payLoad =  payloadTransaction;
			}

            audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
            
            if (serviceDefinitionDto != null) {
            	//TODO mask request keys with mask flag
            	audit.setSourceRequest(JsonUtil.maskValues(payloadTransaction, serviceDefinitionDto.getReqMapping()));
        		jsonXmlService.setQueryPathParams( serviceDefinitionDto, json);
                audit.setServiceID( serviceDefinitionDto.getServiceID() );
        	    audit.setOperationID( serviceDefinitionDto.getOperationID() );

        	    ResponseEntity<Object> returnObjDummy= jsonXmlService.processResponseEntity( payLoad, serviceDefinitionDto, payloadTransaction, audit);
        		
        		HttpHeaders headers = new HttpHeaders();
                headers.set( "Content-Type", serviceDefinitionDto.getContentType());
        		if(serviceDefinitionDto.getSourceResponseFileName()!=null && serviceDefinitionDto.getSourceResponseFileName().length()>0) {
                    headers.set( "Content-Type", "application/json" );
        		}
    			returnObj = jsonXmlService.retrieveSoapBodyOnly( serviceDefinitionDto.getPrePostSetdata(), "RETRIEVE_SOAPBODY_ONLY", returnObjDummy.getBody().toString());
        			
            	responseEntity = new ResponseEntity<>(returnObj, headers, HttpStatus.valueOf(returnObjDummy.getStatusCode().value()));
            } else {
				responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
            
            auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception ex )
        {
        	ex.printStackTrace();
            logger.error( "Exception while processing json2xml request. Reason - ", ex.getMessage());
            
            audit.setStatus( ex.getMessage() );
            audit.setStatusDescription( ex.getMessage() );
            
            Long apiEndTime = System.nanoTime();
    		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+ex.getClass().getName()+"-"+ex.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    
        }
		
		Long apiEndTime = System.nanoTime();
		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        try {
			auditService.saveAudit( audit );
		} catch (Exception e) {
			
			e.printStackTrace();
		}
		
		return responseEntity;
	}
    
    @PutMapping("/execute/{serviceName}/{operationName}/{version}")
    @Operation
	public ResponseEntity<Object> executePut(			
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payload,
            @RequestParam(required = false) Map<String,String> allRequestParams,
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            HttpServletRequest request) throws Exception {

	    ResponseEntity< Object > responseEntity = null;
	    Long apiStartTime =  System.nanoTime();
	    
	    AuditTrail audit = new AuditTrail();
	    audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2XML.toString() );
        
        if (subscriptionKey.isPresent()) {
			logger.info("Subscription is valid");
			ResponseEntity<Object> subscriptionResponseEntity = validateSubscriptionKey(audit, subscriptionKey.get(), serviceName, Double.valueOf(version), operationName);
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
        String payLoad =  "";

		Object returnObj = null;
		try
        {
            String payloadTransaction = "";
            if (payload.isPresent()) {
            	payloadTransaction = payload.get();
            }

            JSONParser parser = new JSONParser();
            JSONObject json=new JSONObject();
			try {
				json = (JSONObject) parser.parse(payloadTransaction);
				if (json.containsKey("content")) {
	            	json = (JSONObject) json.get("content");
	            	payloadTransaction = json.toString();
	            }
	            
	            if( allRequestParams!=null && allRequestParams.size()>0 )
	            {
	            	 for (Map.Entry<String,String> entry : allRequestParams.entrySet()) {
	                     json.put(entry.getKey(), entry.getValue());
	            	 }
	            }
	            payLoad =  json.toString();
			} catch (Exception e) {
				payLoad =  payloadTransaction;
			}

            audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
            
    		List<Object[]> dataObject = repository.retrieveXMLAdapterServiceDetails( serviceName, operationName, Double.valueOf(version) );
    		ServiceDefinitionDTO serviceDefinitionDto  = jsonXmlService.prepareDataObject( serviceName, operationName, Double.valueOf(version), dataObject, audit );
    		
            if (serviceDefinitionDto != null) {
                audit.setServiceID( serviceDefinitionDto.getServiceID() );
        	    audit.setOperationID( serviceDefinitionDto.getOperationID() );
        	    
        		returnObj = jsonXmlService.process(payLoad, serviceDefinitionDto, payloadTransaction, audit);
            	responseEntity = new ResponseEntity<>(returnObj, new HttpHeaders(), HttpStatus.OK);
            } else {
				responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
            
            auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception ex )
        {
            logger.error( "Exception while processing json2xml request. Reason - ", ex.getMessage());
            //ex.printStackTrace();
            
            audit.setStatus( ex.getMessage() );
            audit.setStatusDescription( ex.getMessage() );
            
            Long apiEndTime = System.nanoTime();
    		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+ex.getClass().getName()+"-"+ex.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    
        }
		
		Long apiEndTime = System.nanoTime();
		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
		
		return responseEntity;
	}

    @GetMapping("/execute/{serviceName}/{operationName}/{version}/{id}")
    @Operation
	public ResponseEntity<Object> executeGet(			
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,          
            @PathVariable("id") String id,
            HttpServletRequest request) throws Exception {

	    ResponseEntity< Object > responseEntity = null;
	    Long apiStartTime =  System.nanoTime();
	    
	    AuditTrail audit = new AuditTrail();
	    audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2XML.toString() );
        
        if (subscriptionKey.isPresent()) {
			logger.info("Subscription is valid");
			ResponseEntity<Object> subscriptionResponseEntity = validateSubscriptionKey(audit, subscriptionKey.get(), serviceName, Double.valueOf(version), operationName);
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
        String payLoad =  "";

		Object returnObj = null;
		try
        {
            String payloadTransaction = "";

            JSONParser parser = new JSONParser();
            JSONObject json=new JSONObject();
			try {
				json = (JSONObject) parser.parse(payloadTransaction);
				if (json.containsKey("content")) {
	            	json = (JSONObject) json.get("content");
	            	payloadTransaction = json.toString();
	            }
	            payLoad =  json.toString();
			} catch (Exception e) {
				payLoad =  payloadTransaction;
			}

            audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
            
    		List<Object[]> dataObject = repository.retrieveXMLAdapterServiceDetails( serviceName, operationName, Double.valueOf(version) );
    		ServiceDefinitionDTO serviceDefinitionDto  = jsonXmlService.prepareDataObject( serviceName, operationName, Double.valueOf(version), dataObject, audit );
    		
            if (serviceDefinitionDto != null) {
                audit.setServiceID( serviceDefinitionDto.getServiceID() );
        	    audit.setOperationID( serviceDefinitionDto.getOperationID() );
        	    
        		returnObj = jsonXmlService.process(payLoad, serviceDefinitionDto, payloadTransaction, audit);
            	responseEntity = new ResponseEntity<>(returnObj, new HttpHeaders(), HttpStatus.OK);
            } else {
				responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
            
            auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception ex )
        {
            logger.error( "Exception while processing json2xml request. Reason - ", ex.getMessage());
            
            audit.setStatus( ex.getMessage() );
            audit.setStatusDescription( ex.getMessage() );
            
            Long apiEndTime = System.nanoTime();
    		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+ex.getClass().getName()+"-"+ex.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    
        }
		
		Long apiEndTime = System.nanoTime();
		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
		
		return responseEntity;
	}

    @DeleteMapping("/execute/{serviceName}/{operationName}/{version}/{id}")
    @Operation
	public ResponseEntity<Object> executeDelete(			
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestParam(required = false) Map<String,String> allRequestParams,
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            @PathVariable("id") String id,
            HttpServletRequest request) throws Exception {

	    ResponseEntity< Object > responseEntity = null;
	    Long apiStartTime =  System.nanoTime();
	    
	    AuditTrail audit = new AuditTrail();
	    audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2XML.toString() );
        
        if (subscriptionKey.isPresent()) {
			logger.info("Subscription is valid");
			ResponseEntity<Object> subscriptionResponseEntity = validateSubscriptionKey(audit, subscriptionKey.get(), serviceName, Double.valueOf(version), operationName);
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
        String payLoad =  "";

		Object returnObj = null;
		try
        {
            String payloadTransaction = "";

            JSONParser parser = new JSONParser();
            JSONObject json=new JSONObject();
			try {
				json = (JSONObject) parser.parse(payloadTransaction);
				if (json.containsKey("content")) {
	            	json = (JSONObject) json.get("content");
	            	payloadTransaction = json.toString();
	            }
	            payLoad =  json.toString();
			} catch (Exception e) {
				payLoad =  payloadTransaction;
			}

            audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
            
    		List<Object[]> dataObject = repository.retrieveXMLAdapterServiceDetails( serviceName, operationName, Double.valueOf(version) );
    		ServiceDefinitionDTO serviceDefinitionDto  = jsonXmlService.prepareDataObject( serviceName, operationName, Double.valueOf(version), dataObject, audit );
    		
            if (serviceDefinitionDto != null) {
                audit.setServiceID( serviceDefinitionDto.getServiceID() );
        	    audit.setOperationID( serviceDefinitionDto.getOperationID() );
        	    
        		returnObj = jsonXmlService.process(payLoad, serviceDefinitionDto, payloadTransaction, audit);
            	responseEntity = new ResponseEntity<>(returnObj, new HttpHeaders(), HttpStatus.OK);
            } else {
				responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
            
            auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception ex )
        {
            logger.error( "Exception while processing json2xml request. Reason - ", ex.getMessage());
            //ex.printStackTrace();
            
            audit.setStatus( ex.getMessage() );
            audit.setStatusDescription( ex.getMessage() );
            
            Long apiEndTime = System.nanoTime();
    		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+ex.getClass().getName()+"-"+ex.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    
        }
		
		Long apiEndTime = System.nanoTime();
		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
		
		return responseEntity;
	}

	@PostMapping(value = "/execute", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> execute(
			@RequestHeader("Authorization") Optional<String> authorization,
			@RequestHeader("SubscriptionKey") Optional<String> subscriptionKey, 
			@RequestBody Optional<String> payload,
			HttpServletRequest request) throws Exception {

	    ResponseEntity< Object > responseEntity = null;
	    Long apiStartTime =  System.nanoTime();;
	    
	    AuditTrail audit = new AuditTrail();
        //audit.setAuditTrailId( UUID.randomUUID().toString() );
	    audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2XML.toString() );
        
		Object returnObj = null;
		try
        {
            String payloadTransaction = "";
            if (payload.isPresent()) {
            	payloadTransaction = payload.get();
            }

            JSONParser parser = new JSONParser();
            JSONObject json = (JSONObject) parser.parse(payloadTransaction);
            if (json.containsKey("content")) {
            	json = (JSONObject) json.get("content");
            	payloadTransaction = json.toString();
            }

            JSONObject payloadHeaders = (JSONObject) json.get("header");
            String payload1 = json.get("bodydetails").toString();
            String versionStr = "1.1";
            Double version = 1.1;
            try {
            	if (payloadHeaders.get("version").toString() != null) {
            		versionStr = payloadHeaders.get("version").toString();
            		version = Double.parseDouble(versionStr); 
            	}
            } catch (Exception e) {
            	versionStr = "1.1";
            	version = 1.1;
            	logger.error(e.getMessage());
            }

            String serviceName = payloadHeaders.get("serviceName").toString();
            String operationName = payloadHeaders.get("operationName").toString();
            
            if (subscriptionKey.isPresent()) {
    			logger.info("Subscription is valid");
    			ResponseEntity<Object> subscriptionResponseEntity = validateSubscriptionKey( audit, subscriptionKey.get(), serviceName, Double.valueOf(version), operationName);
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
            
            audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( payloadHeaders, audit );
            
    		List<Object[]> dataObject = repository.retrieveXMLAdapterServiceDetails( serviceName, operationName, version );
    		ServiceDefinitionDTO serviceDefinitionDto  = jsonXmlService.prepareDataObject( serviceName, operationName, Double.valueOf(version), dataObject, audit );
    		
            if (serviceDefinitionDto != null) {
                audit.setServiceID( serviceDefinitionDto.getServiceID() );
        	    audit.setOperationID( serviceDefinitionDto.getOperationID() );
        	    
        		returnObj = jsonXmlService.process(payload1, serviceDefinitionDto, payloadTransaction, audit);
            	responseEntity = new ResponseEntity<>(returnObj, new HttpHeaders(), HttpStatus.OK);
            } else {
            	responseEntity = new ResponseEntity<>(
            			"{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}",
            			new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
            
            auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception ex )
        {
            logger.error( "Exception while processing json2xml request. Reason - ", ex.getMessage());
            //ex.printStackTrace();
            
            audit.setStatus( ex.getMessage() );
            audit.setStatusDescription( ex.getMessage() );
            
            Long apiEndTime = System.nanoTime();
    		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+ex.getClass().getName()+"-"+ex.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    
        }
		
		Long apiEndTime = System.nanoTime();
		long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
		
		return responseEntity;
	}

	private ResponseEntity<Object> validateSubscriptionKey(AuditTrail audit, String subscriptionKey,
			String serviceName, Double version, String operationName ) {
		HttpHeaders headers = new HttpHeaders();
		headers.set( "Content-Type", "application/json" );
    	
    	ChannelOperationDTO channelOperationDTO = channelOperationService.retrieveChannelDetails( subscriptionKey );
    	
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
			List<Object[]> dataObject = repository.retrieveXMLAdapterServiceDetails( serviceName, operationName, version );
    		ServiceDefinitionDTO serviceDefinitionDto  = jsonXmlService.prepareDataObject( serviceName, operationName, Double.valueOf(version), dataObject, audit );
			List<IPWhitelistEntity> whitelistList = jsonXmlService.existsByIP(audit.getIpAddress());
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
		
		if(channelOperationDTO!=null ) {
    		audit.setChannelName(channelOperationDTO.getChannelName());
			if (serviceName != null && serviceName.equals(channelOperationDTO.getServiceName()) 
				&& operationName != null && operationName.equals(channelOperationDTO.getOperationName() )   )
    	        {
				
					if (channelOperationDTO.getActive()== 1) {
						logger.info("API not activated for this channel");
						return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"API not activated for this channel\"}", headers, HttpStatus.BAD_REQUEST);
					} 
					
    	            // Check validity
    	            Date expirationDate = getZeroTimeDate( channelOperationDTO.getExpirationDate() );
    	            Date currentDate = getZeroTimeDate( new Date() );
    	            
    	            if( currentDate.before( expirationDate ) || currentDate.equals( expirationDate ) )
    	            {
    	                logger.info( "Subscription is valid" );
    	                return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Valid Subscription\"}", headers, HttpStatus.OK);
    	            }
    	            else if( currentDate.after( expirationDate ) )
    	            {
    	                logger.warn( "Subscription is expired" );
    	                return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Subscription Expired\"}", headers, HttpStatus.BAD_REQUEST);
    	            }
    	            else {
    	            	return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", headers, HttpStatus.BAD_REQUEST);
    	            }
    	        }
    	        else {
	            	return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", headers, HttpStatus.BAD_REQUEST);
    	        }
        
    	} else {
        	return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Subscription\"}", headers, HttpStatus.BAD_REQUEST);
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
    
    //@PostMapping(value = "/merchantJson", produces = MediaType.APPLICATION_XML_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody  String merchantLookupJson(@RequestBody String request) {
        String response = null;
        try {
            System.out.println("Input jason" + request);

            logger.info("Input jason" + request);
            ObjectMapper mapper = new ObjectMapper();

            Object srcRequestObj = null;
			/*try {
				String jarFile = applicationJarPath + "/" + service.getName() + "/"+service.getName() +".jar";
				APIManagerUtilities.addPath(jarFile);
			} catch (Exception e) {
				//logger.error("Error while loading the application jar " + e);
			}*/
            //String jsonRequestClassName = "com.finscape.xmltransformer.dto.Merchants";

            String jsonRequestClassName = "com.finscape.xmltransformer.dto." + StringUtils.capitalize("merchantLookup");
            if (jsonRequestClassName != null) {
                srcRequestObj = mapper.readValue(request, Class.forName(jsonRequestClassName));
            }

            Map<String, String> requestObjectParams = new HashMap<>();
            requestObjectParams.put("payment.onlineFTRequest.instId", "10002");
            requestObjectParams.put("payment.onlineFTRequest.password", "!craftSili@ZA1");

            for (Map.Entry<String, String> entry : requestObjectParams.entrySet()) {

                System.out.println("Item : " + entry.getKey() + " Count : " + entry.getValue());
                PropertyUtils.setNestedProperty(srcRequestObj, entry.getKey(), entry.getValue());
            }


          //  requestObjectParams.forEach((k,v)->PropertyUtils.setNestedProperty(srcRequestObj, "payment.onlineFTRequest.instId","10002"););
          //  PropertyUtils.setNestedProperty(srcRequestObj, "payment.onlineFTRequest.instId","10002");
          //  PropertyUtils.setNestedProperty(srcRequestObj, "payment.onlineFTRequest.password","!craftSili@ZA1");

            String srcRequestObjClassName = srcRequestObj.getClass().getSimpleName();
            System.out.println("Class name" + srcRequestObjClassName);
            String replaceHeadBeginString = "<" + srcRequestObjClassName + ">";
            String replaceHeadCloseString = "</" + srcRequestObjClassName + ">";

            //Merchants merchants = mapper.readValue(request, Merchants.class);
            ObjectMapper xmlMapper = new XmlMapper();
            //String tree = xmlMapper.writeValueAsString(merchants);
            String tree = xmlMapper.writeValueAsString(srcRequestObj);
            //tree= tree.replaceAll("<Merchants>", "").replaceAll("</Merchants>", "");
            tree = tree.replaceAll(replaceHeadBeginString, "").replaceAll(replaceHeadCloseString, "");

            System.out.println("String updated" + tree);

          //  String paytmMerchantsLookUpResponse = paytmProxy.MerchCustlookup("Basic " + buildBasicAuth("admin", "password"), tree);

           // JsonNode node = xmlMapper.readTree(paytmMerchantsLookUpResponse.getBytes());
           // response = mapper.writeValueAsString(node);
          //  System.out.println("Updated ++++++++++++++" + paytmMerchantsLookUpResponse);

           // @Param(value = "queryParams") Map<String, String> queryParams
            Map<String, String> queryParams = new HashMap<>();
            queryParams.put("name", "finscape");
            queryParams.put("account", "account");

            Map<String, Object> headers = new HashMap<>();
          //  String url="http://localhost:8081/merchantLookup";
          //  String url="http://localhost:8081/merchantLookup";
           String url="https://10.253.1.25:8181/ZWS/zanaco/services/vMerchCustomer";
            headers.put("Content-Type", "application/xml");

            FeignClientProxy feignClientProxy = Feign.builder()
                    //  .encoder(new GsonEncoder())
                    //   .decoder(new GsonDecoder())
                    .requestInterceptor(new BasicAuthRequestInterceptor("Test", "test_zanaco$1"))
                   // .target(FeignClientProxy.class, "http://localhost:8081/merchantJson");
                    .target(FeignClientProxy.class, url);

            FeignClientProxy feignClientProxy1 = Feign.builder()
                    //  .encoder(new GsonEncoder())
                    //   .decoder(new GsonDecoder())
                    .requestInterceptor(new BasicAuthRequestInterceptor("admin", "password"))
                    .target(FeignClientProxy.class, "http://localhost:8081/merchantJson");

          //  String paytmMerchantsLookUpResponse1 = feignClientProxy.merchCustlookup(tree);
            String paytmMerchantsLookUpResponse1 = feignClientProxy.post(headers,tree);
           //  String paytmMerchantsLookUpResponse1 = feignClientProxy.get("Name","Account");
            System.out.println("------------------" + paytmMerchantsLookUpResponse1);
            response=paytmMerchantsLookUpResponse1;
           /* JsonMapping jsonMapping = JsonMapping.builder()
                    .authenticationScheme("basic")
                    .httpMethod("POST")
                    .httpHeader("application/xml")
                    //.producerContentType("application/xml")
                    //.producerResponseContentType("applicatin/xml")
                    .serviceID("12434")
                    .operationID("12434")
                    .userId("admin")
                    .password("password")
                    .serviceUrl("http://localhost:8081/merchantJson")
                    .build();
            jsonMappingRepository.save(jsonMapping);
*/

           /* ServiceLog serviceLog= ServiceLog.builder().serviceName("Customer Service")
                                    .operationName("Fetch Customer Details")
                                    .serviceType("Json2SOAP")
                                    .apiId("2132134")
                                    .method("POST")
                                    .ipAddress("172.10.24.19")
                                    .apiTime(100)
                                    .subscriptionId("MTN")
                                    .userId("MTN")
                                    .url("https://12.34.343.25/Customer/")
                                    .status("Success")
                                    .responseCode(200)
                                    .backendResponseCode(200)
                                    .apiRegion("APAC")
                                    .requestTimestamp1(new Date())
                                    .build();
            serviceLogRepository.save(serviceLog);
            logger.info(serviceLog.toString());*/

            //System.out.print(serviceLogRepository.findAll().toString());

        } catch (Exception e) {
            e.printStackTrace();
        }
        return response;
    }
    
    
    
}
