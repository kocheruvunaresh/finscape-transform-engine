package com.finscape.jsontransformer.controller;

import java.util.Calendar;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.http.HttpServletRequest;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RestController;

import com.google.gson.JsonObject;
import com.finscape.jsontransformer.audit.service.AuditService;
import com.finscape.jsontransformer.audit.utils.AuditUtils;
import com.finscape.jsontransformer.service.APIManagerService;
import com.finscape.jsontransformer.service.ChannelOperationService;
import com.finscape.jsontransformer.service.ISOService;
import com.finscape.jsontransformer.service.Json2JsonService;
import com.finscape.jsontransformer.service.RateLimiter;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.commonlib.dto.ChannelOperationDTO;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.ServiceType;

import io.github.bucket4j.Bucket;
import io.swagger.v3.oas.annotations.Operation;

/**
 * @author Naresh
 */
@RestController
@CrossOrigin
public class APIManagerController
{
    private static Logger              logger = LoggerFactory.getLogger( APIManagerController.class );

    @Autowired
    private APIManagerService          genericService;

    @Autowired
    private Json2JsonService           json2jsonService;

    @Autowired
    private ISOService           	   isoService;
    
    @Autowired
    private AuditUtils                 auditUtils;
    
    @Autowired
    private AuditService auditService;
    
    @Autowired
    private ChannelOperationService channelOperationService;
    
	@Autowired
	private CommonUtil commonUtil;
	
	@Autowired
	RateLimiter rateLimiter;
	  
    @SuppressWarnings( "unchecked" )
    @PostMapping("/execute/{serviceName}/{operationName}/{version}")
    @Operation
    public ResponseEntity< Object > executePost( 
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payload,
            @RequestParam(required = false) Map<String,String> allRequestParams,
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            HttpServletRequest request) throws Exception
    {
        ResponseEntity< Object > responseEntity = null;
        
        Long apiStartTime =  System.nanoTime();
        
        AuditTrail audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2JSON.toString() );
        
        try
        {
            
			if (subscriptionKey.isPresent()) {
				logger.info("Subscription is valid");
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
            
            String payloadTransaction = "";
            JSONParser parser = new JSONParser();
            JsonObject json= new JsonObject ();
            if ( payload.isPresent() )
            {
                payloadTransaction = payload.get();
                json= commonUtil.convertPayloadAsJSONObject(payloadTransaction);
            }
			 
            if( json.get( "content" ) !=null)
            {
                json = json.getAsJsonObject( "content" );
            } 
            
            if( allRequestParams!=null && allRequestParams.size()>0 )
            {
            	 for (Map.Entry<String,String> entry : allRequestParams.entrySet()) {
                     json.addProperty(entry.getKey(), entry.getValue());
            	 }
            }
            
    		audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
    		
			ServiceDefinitionDTO definition = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version), audit);
            if ( definition != null )
            {

                String serviceID = definition.getServiceID();
                String operationID = definition.getOperationID();
                audit.setServiceID( serviceID );
                audit.setOperationID( operationID );
                audit.setMethod(definition.getHttpMethod());
                
                // fetching the headers from input request
				Enumeration<String> headerNames = request.getHeaderNames();
				Map<String, String> inpuRequestHeaders = new HashMap<>();

				while (headerNames.hasMoreElements()) {
					String headerName = headerNames.nextElement();
					String headerValue = request.getHeader(headerName);
					inpuRequestHeaders.put(headerName, headerValue);
				}
				definition.setInpuRequestHeaders(inpuRequestHeaders);
                // headers end
				if (definition.getDbParams() != null && definition.getDbParams().length() > 0) {
					JSONObject dbParamsJson = (JSONObject) parser.parse(definition.getDbParams());

					if (dbParamsJson != null && dbParamsJson.keySet().size() > 0) {
						for (Object key : dbParamsJson.keySet()) {
							json.addProperty(key.toString(), dbParamsJson.get(key.toString()).toString());
						}
					}
				}
                
                String payloadContent = json.toString();
                String isXMLInputFlag = commonUtil.isXMLInput(payloadTransaction);

                ResponseEntity< String > responseEntityDummy = json2jsonService.executeV2( payloadContent, definition, audit, isXMLInputFlag );

                if ( responseEntityDummy != null && responseEntityDummy.getStatusCode() == HttpStatus.ACCEPTED )
                {
                    JSONObject body = ( JSONObject ) parser.parse( responseEntityDummy.getBody() );

                    JSONObject resObj = new JSONObject();
                    resObj.put( "apiResponseBody", body );
                    resObj.put( "apiResponseStatusCode", responseEntityDummy.getStatusCode().toString()  );
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );
                    if ("text/xml".equals(definition.getContentTypeResp()) || "application/xml".equals(definition.getContentTypeResp()))                    {
                        headers.set( "Content-Type", definition.getContentTypeResp());
                    }
                    responseEntity = new ResponseEntity<>( resObj.toString(), headers, HttpStatus.OK );
                }
                else
                {
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );
                    if ("text/xml".equals(definition.getContentTypeResp()) || "application/xml".equals(definition.getContentTypeResp()))                    {
                        headers.set( "Content-Type", definition.getContentTypeResp());
                    }
                    if(responseEntityDummy.getBody()!=null ) {
                        responseEntity = new ResponseEntity<>( responseEntityDummy.getBody(), headers, responseEntityDummy.getStatusCode() );
                    } else {
                        responseEntity = new ResponseEntity<>( "", headers, responseEntityDummy.getStatusCode() );
                    }
                }
            } else {
            	responseEntity = new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name or Version\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
    		
    		auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception e )
        {
            logger.error( "Exception while processing json2json request. Reason - ",  e.getMessage() );
            
            audit.setStatus( e.getMessage() );
            audit.setStatusDescription( e.getMessage() );
            
            Long apiEndTime = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+e.getClass().getName()+"-"+e.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

        }
        
        Long apiEndTime = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
        
        return responseEntity;
    }
 
    @SuppressWarnings( "unchecked" )
    @GetMapping("/execute/{serviceName}/{operationName}/{version}/{id}")
    @Operation
    public ResponseEntity< Object > executeGet( 
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            @PathVariable("id") String id,
            HttpServletRequest request) throws Exception
    {
        ResponseEntity< Object > responseEntity = null;
        
        Long apiStartTime =  System.nanoTime();
        
        AuditTrail audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2JSON.toString() );
       
        try
        {
            
        	if (subscriptionKey.isPresent()) {
				logger.info("Subscription is valid");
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
            
            String payloadTransaction = "";
            JSONParser parser = new JSONParser();
            JsonObject json= new JsonObject();
    		audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
    		
			ServiceDefinitionDTO definition = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version), audit);
            if ( definition != null )
            {
            	if(!(HttpMethod.GET.toString().equals(definition.getHttpMethod().toString()))) {
            		 HttpHeaders headers = new HttpHeaders();
                     headers.set( "Content-Type", "application/json" );
                    return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Unsupported Method Type\"}", headers, HttpStatus.METHOD_NOT_ALLOWED );
            	}
            	
            	//Fetching the headers from input request
				Enumeration<String> headerNames = request.getHeaderNames();
				Map<String, String> inpuRequestHeaders = new HashMap<>();

				while (headerNames.hasMoreElements()) {
					String headerName = headerNames.nextElement();
					String headerValue = request.getHeader(headerName);
					inpuRequestHeaders.put(headerName, headerValue);
				}
				definition.setInpuRequestHeaders(inpuRequestHeaders);
                // Headers end
				
				if (definition.getPathParams() != null && definition.getPathParams().length() > 0) {
					JSONObject pathParams = (JSONObject) parser.parse(definition.getPathParams());

					if (pathParams != null && pathParams.keySet().size() > 0) {
						for (Object key : pathParams.keySet()) {
							json.addProperty(key.toString(), id);
						}
					}
				}
                 
                String serviceID = definition.getServiceID();
                String operationID = definition.getOperationID();

                audit.setServiceID( serviceID );
                audit.setOperationID( operationID );
                String isXMLInputFlag = commonUtil.isXMLInput(payloadTransaction);

                ResponseEntity< String > responseEntityDummy = json2jsonService.executeV2( json.toString(), definition, audit,isXMLInputFlag );

                if ( responseEntityDummy != null && responseEntityDummy.getStatusCode() == HttpStatus.ACCEPTED )
                {
                    JSONObject body = ( JSONObject ) parser.parse( responseEntityDummy.getBody() );

                    JSONObject resObj = new JSONObject();
                    resObj.put( "apiResponseBody", body );
                    resObj.put( "apiResponseStatusCode", responseEntityDummy.getStatusCode().toString()  );
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );

                    responseEntity = new ResponseEntity<>( resObj.toString(), headers, HttpStatus.OK );
                }
                else
                {
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );
                    
                    if(responseEntityDummy.getBody()!=null ) {
                        responseEntity = new ResponseEntity<>( responseEntityDummy.getBody(), headers, responseEntityDummy.getStatusCode() );
                    } else {
                        responseEntity = new ResponseEntity<>( "", headers, responseEntityDummy.getStatusCode() );
                    }
                }
            } else {
            	responseEntity = new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name or Version\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
    		
    		auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception e )
        {
            logger.error( "Exception while processing json2json request. Reason - ",  e.getMessage() );
            
            audit.setStatus( e.getMessage() );
            audit.setStatusDescription( e.getMessage() );
            
            Long apiEndTime = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+e.getClass().getName()+"-"+e.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

        }
        
        Long apiEndTime = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
        
        return responseEntity;
    }
    /*
    @SuppressWarnings( "unchecked" )
    @GetMapping("/execute/{serviceName}/{operationName}/{version}")
    @Operation
    public ResponseEntity< Object > executeGetrequest( 
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payload,
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version, 
            HttpServletRequest request) throws Exception
    {
        ResponseEntity< Object > responseEntity = null;
        
        Long apiStartTime =  System.nanoTime();
        
        AuditTrail audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2JSON.toString() );
       
        try
        {
            
        	if (subscriptionKey.isPresent()) {
				logger.info("Subscription is valid");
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
            
        	String payloadTransaction = "";
        	JSONParser parser = new JSONParser();
            JsonObject json= new JsonObject();
            if ( payload.isPresent() )
            {
                payloadTransaction = payload.get();
            	json = commonUtil.convertPayloadAsJSONObject(payloadTransaction);
            }
            
            if( json.get( "content" ) !=null)
            {
                json =  json.getAsJsonObject( "content" );
            }

    		audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
    		
			ServiceDefinitionDTO definition = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version), audit);
            if ( definition != null )
            {
            	if(!(HttpMethod.GET.toString().equals(definition.getHttpMethod().toString()))) {
            		 HttpHeaders headers = new HttpHeaders();
                     headers.set( "Content-Type", "application/json" );
                    return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Unsupported Method Type\"}", headers, HttpStatus.METHOD_NOT_ALLOWED );
            	}
                
                String serviceID = definition.getServiceID();
                String operationID = definition.getOperationID();

                audit.setServiceID( serviceID );
                audit.setOperationID( operationID );
                String isXMLInputFlag = commonUtil.isXMLInput(payloadTransaction);

                ResponseEntity< String > responseEntityDummy = json2jsonService.executeV2( json.toString(), definition, audit,isXMLInputFlag );

                if ( responseEntityDummy != null && responseEntityDummy.getStatusCode() == HttpStatus.ACCEPTED )
                {
                    JSONObject body = ( JSONObject ) parser.parse( responseEntityDummy.getBody() );

                    JSONObject resObj = new JSONObject();
                    resObj.put( "apiResponseBody", body );
                    resObj.put( "apiResponseStatusCode", responseEntityDummy.getStatusCode().toString()  );
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );

                    responseEntity = new ResponseEntity<>( resObj.toString(), headers, HttpStatus.OK );
                }
                else
                {
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );
                    if(responseEntityDummy.getBody()!=null ) {
                        responseEntity = new ResponseEntity<>( responseEntityDummy.getBody(), headers, responseEntityDummy.getStatusCode() );
                    } else {
                        responseEntity = new ResponseEntity<>( "", headers, responseEntityDummy.getStatusCode() );
                    }
                }
            } else {
            	responseEntity = new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name or Version\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
    		
    		auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception e )
        {
        	e.printStackTrace();
            logger.error( "Exception while processing json2json request. Reason - ",  e.getMessage() );
            
            audit.setStatus( e.getMessage() );
            audit.setStatusDescription( e.getMessage() );
            
            Long apiEndTime = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+e.getClass().getName()+"-"+e.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

        }
        
        Long apiEndTime = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
        
        return responseEntity;
    }
    */
    
    @SuppressWarnings( "unchecked" )
    @DeleteMapping ("/execute/{serviceName}/{operationName}/{version}/{id}")
    @Operation
    public ResponseEntity< Object > executeDelete ( 
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            @PathVariable("id") String id,
            HttpServletRequest request) throws Exception
    {
        ResponseEntity< Object > responseEntity = null;
        
        Long apiStartTime =  System.nanoTime();
        
        AuditTrail audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2JSON.toString() );
       
        try
        {
            
        	if (subscriptionKey.isPresent()) {
				logger.info("Subscription is valid");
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
            
            String payloadTransaction = "";
            JSONParser parser = new JSONParser();
            JsonObject json= new JsonObject();
    		audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
    		
			ServiceDefinitionDTO definition = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version), audit);
            if ( definition != null )
            {
            	if(!(HttpMethod.DELETE.toString().equals(definition.getHttpMethod().toString()))) {
            		 HttpHeaders headers = new HttpHeaders();
                     headers.set( "Content-Type", "application/json" );
                    return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Unsupported Method Type\"}", headers, HttpStatus.METHOD_NOT_ALLOWED );
            	}
                
				if (definition.getPathParams() != null && definition.getPathParams().length() > 0) {
					JSONObject pathParams = (JSONObject) parser.parse(definition.getPathParams());

					if (pathParams != null && pathParams.keySet().size() > 0) {
						for (Object key : pathParams.keySet()) {
							json.addProperty(key.toString(), id);
						}
					}
				}
                 
                String serviceID = definition.getServiceID();
                String operationID = definition.getOperationID();

                audit.setServiceID( serviceID );
                audit.setOperationID( operationID );
                String isXMLInputFlag = commonUtil.isXMLInput(payloadTransaction);

                ResponseEntity< String > responseEntityDummy = json2jsonService.executeV2( json.toString(), definition, audit,isXMLInputFlag );

               if ( responseEntityDummy != null && responseEntityDummy.getStatusCode() == HttpStatus.ACCEPTED )
                {
                    JSONObject body = ( JSONObject ) parser.parse( responseEntityDummy.getBody() );

                    JSONObject resObj = new JSONObject();
                    resObj.put( "apiResponseBody", body );
                    resObj.put( "apiResponseStatusCode", responseEntityDummy.getStatusCode().toString()  );
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );

                    responseEntity = new ResponseEntity<>( resObj.toString(), headers, HttpStatus.OK );
                }
                else
                {
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );
                    if(responseEntityDummy.getBody()!=null ) {
                        responseEntity = new ResponseEntity<>( responseEntityDummy.getBody(), headers, responseEntityDummy.getStatusCode() );
                    } else {
                        responseEntity = new ResponseEntity<>( "", headers, responseEntityDummy.getStatusCode() );
                    }
                }
            } else {
            	responseEntity = new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name or Version\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
    		
    		auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception e )
        {
            logger.error( "Exception while processing json2json request. Reason - ",  e.getMessage() );
            
            audit.setStatus( e.getMessage() );
            audit.setStatusDescription( e.getMessage() );
            
            Long apiEndTime = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+e.getClass().getName()+"-"+e.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

        }
        
        Long apiEndTime = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
        
        return responseEntity;
    }
    
    @SuppressWarnings( "unchecked" )
    @PutMapping ("/execute/{serviceName}/{operationName}/{version}")
    @Operation
    public ResponseEntity< Object > executePut( 
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payload,
            @RequestParam(required = false) Map<String,String> allRequestParams,
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            HttpServletRequest request) throws Exception
    {
        ResponseEntity< Object > responseEntity = null;
        
        Long apiStartTime =  System.nanoTime();
        
        AuditTrail audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2JSON.toString() );
       
        try
        {
            
        	if (subscriptionKey.isPresent()) {
				logger.info("Subscription is valid");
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
            
            String payloadTransaction = "";
            if ( payload.isPresent() )
            {
                payloadTransaction = payload.get();
            }

            JSONParser parser = new JSONParser();
            JsonObject json= commonUtil.convertPayloadAsJSONObject(payloadTransaction);
            if( json.get( "content" ) !=null)
            {
                json = json.getAsJsonObject( "content" );
            }
            
            if( allRequestParams!=null && allRequestParams.size()>0 )
            {
            	 for (Map.Entry<String,String> entry : allRequestParams.entrySet()) {
                     json.addProperty(entry.getKey(), entry.getValue());
            	 }
            }
            
            String payloadContent = json.toString();
    		audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
    		
			ServiceDefinitionDTO definition = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version), audit);
            if ( definition != null )
            {
            	if(!(HttpMethod.PUT.toString().equals(definition.getHttpMethod().toString()))) {
            		 HttpHeaders headers = new HttpHeaders();
                     headers.set( "Content-Type", "application/json" );
                    return new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Unsupported Method Type\"}", headers, HttpStatus.METHOD_NOT_ALLOWED );
            	}
                
                String serviceID = definition.getServiceID();
                String operationID = definition.getOperationID();

                audit.setServiceID( serviceID );
                audit.setOperationID( operationID );
                String isXMLInputFlag = commonUtil.isXMLInput(payloadTransaction);
              
                //Fetching the headers from input request
				Enumeration<String> headerNames = request.getHeaderNames();
				Map<String, String> inpuRequestHeaders = new HashMap<>();

				while (headerNames.hasMoreElements()) {
					String headerName = headerNames.nextElement();
					String headerValue = request.getHeader(headerName);
					inpuRequestHeaders.put(headerName, headerValue);
				}
				definition.setInpuRequestHeaders(inpuRequestHeaders);
                // Headers end

                ResponseEntity< String > responseEntityDummy = json2jsonService.executeV2( payloadContent, definition, audit, isXMLInputFlag);

                if ( responseEntityDummy != null && responseEntityDummy.getStatusCode() == HttpStatus.ACCEPTED )
                {
                    JSONObject body = ( JSONObject ) parser.parse( responseEntityDummy.getBody() );

                    JSONObject resObj = new JSONObject();
                    resObj.put( "apiResponseBody", body );
                    resObj.put( "apiResponseStatusCode", responseEntityDummy.getStatusCode().toString()  );
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );

                    responseEntity = new ResponseEntity<>( resObj.toString(), headers, HttpStatus.OK );
                }
                else
                {
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );
                    if(responseEntityDummy.getBody()!=null ) {
                        responseEntity = new ResponseEntity<>( responseEntityDummy.getBody(), headers, responseEntityDummy.getStatusCode() );
                    } else {
                        responseEntity = new ResponseEntity<>( "", headers, responseEntityDummy.getStatusCode() );
                    }
                }
            } else {
            	responseEntity = new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name or Version\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
    		
    		auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception e )
        {
            logger.error( "Exception while processing json2json request. Reason - ",  e.getMessage() );
            
            audit.setStatus( e.getMessage() );
            audit.setStatusDescription( e.getMessage() );
            
            Long apiEndTime = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+e.getClass().getName()+"-"+e.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

        }
        
        Long apiEndTime = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
        
        return responseEntity;
    }
    
    @SuppressWarnings("unchecked")
	@PostMapping( "/execute/download" )
    @Operation
    public ResponseEntity< byte[] > executeDownload( 
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payload,
            HttpServletRequest request) throws Exception
    {
        ResponseEntity< byte[] > responseEntity = null;
        Long apiStartTime =  System.nanoTime();;
        
        AuditTrail audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2XML.toString() );
        
		if (subscriptionKey.isPresent()) {
            logger.info( "Subscription is valid" );
			ChannelOperationDTO dataObject = channelOperationService.retrieveChannelDetails(subscriptionKey.get());
			if (dataObject != null) {
				audit.setChannelName(dataObject.getChannelName());
			}
		}
        
        try
        {
            String payloadTransaction = "";
            if ( payload.isPresent() )
            {
                payloadTransaction = payload.get();
            }

            JSONParser parser = new JSONParser();
            JSONObject json = ( JSONObject ) parser.parse( payloadTransaction );
            if( json.containsKey( "content" ) )
            {
                json = ( JSONObject ) json.get( "content" );
            }

            String version = "1.1";
            String payloadContent = json.get( "bodydetails" ).toString();
            JSONObject payloadHeaders = ( JSONObject ) json.get( "header" );
            try
            {
                if ( payloadHeaders.get( "version" ).toString() != null )
                {
                    version = payloadHeaders.get( "version" ).toString();
                }
            }
            catch ( Exception e )
            {
                version = "1.1";
                logger.error( e.getMessage() );
            }

            String serviceName = payloadHeaders.get( "serviceName" ).toString();
            String operationName = payloadHeaders.get( "operationName" ).toString();

            audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( commonUtil.convertPayloadAsJSONObject( json.get( "header" ).toString()), audit );
            
            JSONObject ids = genericService.getServiceAndOperationIdsByNames( serviceName, operationName, version );
            if ( ids == null )
            {
            	String responseMsg = "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}";
            	byte[] resBytes = responseMsg.getBytes();
                responseEntity = new ResponseEntity<>( resBytes, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR );
            }

            String serviceID = ids.get( "serviceId" ).toString();
            String operationID = ids.get( "operationId" ).toString();
            
            audit.setServiceID( serviceID );
            audit.setOperationID( operationID );

			ServiceDefinitionDTO definition = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version), audit);
            ResponseEntity< byte[] > responseEntityDummy = json2jsonService.executeDownload( payloadContent, definition, audit );
            
            if (responseEntityDummy!=null && responseEntityDummy.getStatusCode() == HttpStatus.ACCEPTED )
            {
                JSONObject body = ( JSONObject ) parser.parse( responseEntityDummy.toString() );

                JSONObject resObj = new JSONObject();
                resObj.put( "apiResponseBody", body );
                resObj.put( "apiResponseStatusCode", responseEntityDummy.getStatusCode() );
                HttpHeaders headers = new HttpHeaders();
                headers.set( "Content-Type", "application/json" );

                responseEntity = new ResponseEntity<>( resObj.toString().getBytes(), headers, HttpStatus.OK );
            }
            else
            {
                HttpHeaders headers = new HttpHeaders();
                headers.set( "Content-Type", "application/json" );
                responseEntity = new ResponseEntity<>( responseEntityDummy.getBody(), headers, responseEntityDummy.getStatusCode() );
            }
            
            auditUtils.auditResponseEntityByte( responseEntity, audit );
        }
        catch ( Exception e )
        {
            e.printStackTrace();
            audit.setStatus( e.getMessage() );
            audit.setStatusDescription( e.getMessage() );
        }

        Long apiEndTime = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
        
        return responseEntity;
    }
    
    @PostMapping("/iso/{serviceName}/{operationName}/{version}")
    @Operation
    public ResponseEntity< Object > iso ( 
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payload,
            @RequestParam(required = false) Map<String,String> allRequestParams,
            @PathVariable("serviceName") String serviceName,
            @PathVariable("operationName") String operationName,
            @PathVariable("version") String version,
            HttpServletRequest request) throws Exception
    {
        ResponseEntity< Object > responseEntity = null;
        
        Long apiStartTime =  System.nanoTime();
        
        AuditTrail audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2ISO.toString() );
        
        try
        {
        	
        	if (subscriptionKey.isPresent()) {
				logger.info("Subscription is valid");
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
        	
        	String payloadTransaction = "";
            JsonObject json= new JsonObject ();
            if ( payload.isPresent() )
            {
                payloadTransaction = payload.get();
                json= commonUtil.convertPayloadAsJSONObject(payloadTransaction);
            }
			 
            if( json.get( "content" ) !=null)
            {
                json = json.getAsJsonObject( "content" );
            } 
            
            if( allRequestParams!=null && allRequestParams.size()>0 )
            {
            	 for (Map.Entry<String,String> entry : allRequestParams.entrySet()) {
                     json.addProperty(entry.getKey(), entry.getValue());
            	 }
            }
            
    		audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
    		
			ServiceDefinitionDTO definition = genericService.prepareISODataObject(serviceName, operationName, Double.valueOf(version), audit);
            if ( definition != null )
            {
                String serviceID = definition.getServiceID();
                String operationID = definition.getOperationID();

                audit.setServiceID( serviceID );
                audit.setOperationID( operationID );
                responseEntity = isoService.execute( json, definition, audit );
            }else {
            	HttpHeaders headers = new HttpHeaders();
            	headers.set( "Content-Type", "application/json" );
            	responseEntity = new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name or Version\"}", headers, HttpStatus.INTERNAL_SERVER_ERROR);
            }
    		
    		auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception e )
        {
            logger.error( "Exception while processing json2iso request. Reason - ", e.getClass().getName());
            
            audit.setStatus( e.getMessage() );
            audit.setStatusDescription( e.getMessage() );
            
            Long apiEndTime = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+e.getClass().getName()+"-"+e.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

        }
        
        Long apiEndTime = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
        
        return responseEntity;
    }
   
    @SuppressWarnings( "unchecked" )
    @PostMapping( "/execute" )
    @Operation
    public ResponseEntity< Object > execute( 
            @RequestHeader(required = false, value = "SubscriptionKey" ) Optional< String > subscriptionKey, 
            @RequestBody Optional<String> payload,
            HttpServletRequest request ) throws Exception
    {
        ResponseEntity< Object > responseEntity = null;
        
        Long apiStartTime =  System.nanoTime();
        
        AuditTrail audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2JSON.toString() );
       
        try
        {
            
            String payloadTransaction = "";
            if ( payload.isPresent() )
            {
                payloadTransaction = payload.get();
            }

            JSONParser parser = new JSONParser();
            JSONObject json = ( JSONObject ) parser.parse( payloadTransaction );
            if( json.containsKey( "content" ) )
            {
                json = ( JSONObject ) json.get( "content" );
            }

            String version = "1.1";
            String payloadContent = json.get( "bodydetails" ).toString();
            JSONObject payloadHeaders = ( JSONObject ) json.get( "header" );
            try
            {
                if ( payloadHeaders.get( "version" ).toString() != null )
                {
                    version = payloadHeaders.get( "version" ).toString();
                }
            }
            catch ( Exception e )
            {
                version = "1.1";
                logger.error( e.getMessage() );
            }
            
            String serviceName = payloadHeaders.get("serviceName").toString();
    		String operationName = payloadHeaders.get("operationName").toString();
    		
    		audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            if (subscriptionKey.isPresent()) {
				logger.info("Subscription is valid");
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
			
            auditUtils.auditPayloadHeaders( commonUtil.convertPayloadAsJSONObject( json.get( "header" ).toString()), audit );
    		
			ServiceDefinitionDTO definition = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version), audit);
            if ( definition != null )
            {
                String serviceID = definition.getServiceID();
                String operationID = definition.getOperationID();

                audit.setServiceID( serviceID );
                audit.setOperationID( operationID );
                String isXMLInputFlag = commonUtil.isXMLInput(payloadTransaction);
                
                //Fetching the headers from input request
				Enumeration<String> headerNames = request.getHeaderNames();
				Map<String, String> inpuRequestHeaders = new HashMap<>();

				while (headerNames.hasMoreElements()) {
					String headerName = headerNames.nextElement();
					String headerValue = request.getHeader(headerName);
					inpuRequestHeaders.put(headerName, headerValue);
				}
				definition.setInpuRequestHeaders(inpuRequestHeaders);
                // Headers end
				

                ResponseEntity< String > responseEntityDummy = json2jsonService.executeV2( payloadContent, definition, audit, isXMLInputFlag );

                if ( responseEntityDummy != null && responseEntityDummy.getStatusCode() == HttpStatus.ACCEPTED )
                {
                    JSONObject body = ( JSONObject ) parser.parse( responseEntityDummy.getBody() );

                    JSONObject resObj = new JSONObject();
                    resObj.put( "apiResponseBody", body );
                    resObj.put( "apiResponseStatusCode", responseEntityDummy.getStatusCode().toString()  );
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );

                    responseEntity = new ResponseEntity<>( resObj.toString(), headers, HttpStatus.OK );
                }
                else
                {
                    HttpHeaders headers = new HttpHeaders();
                    headers.set( "Content-Type", "application/json" );
                    responseEntity = new ResponseEntity<>( responseEntityDummy.getBody(), headers, responseEntityDummy.getStatusCode() );
                }
            } else {
            	  HttpHeaders headers = new HttpHeaders();
                  headers.set( "Content-Type", "application/json" );
            	responseEntity = new ResponseEntity<>( "{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name or Version\"}", headers, HttpStatus.INTERNAL_SERVER_ERROR);
            }
    		
    		auditUtils.auditResponseEntity( responseEntity, audit );
        }
        catch ( Exception e )
        {
            logger.error( "Exception while processing json2json request. Reason - ",  e.getMessage() );
            
            audit.setStatus( e.getMessage() );
            audit.setStatusDescription( e.getMessage() );
            
            Long apiEndTime = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

            audit.setApiTime( apiTime );

            logger.info( "Execution took {} ms", apiTime );
            logger.info( audit.toString() );

            auditService.saveAudit( audit );
            
        	return new ResponseEntity<>("{\"status\": \"failure\", \"message\": \""+e.getClass().getName()+"-"+e.getMessage()+"\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

        }
        
        Long apiEndTime = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEndTime - apiStartTime );

        audit.setApiTime( apiTime );

        logger.info( "Execution took {} ms", apiTime );
        logger.info( audit.toString() );

        auditService.saveAudit( audit );
        
        return responseEntity;
    }
 
	private ResponseEntity< Object > validateSubscriptionKey(AuditTrail audit, String subscriptionKey, String serviceName, String version, String operationName) {
    	try {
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
				
				ServiceDefinitionDTO serviceDefinitionDto = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version), audit);
				List<IPWhitelistEntity> whitelistList = genericService.existsByIP(audit.getIpAddress());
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
		} catch (Exception e) {
			e.printStackTrace();
			return null;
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