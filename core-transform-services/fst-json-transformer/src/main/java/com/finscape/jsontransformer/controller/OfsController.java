package com.finscape.jsontransformer.controller;

import java.util.Calendar;
import java.util.Date;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.finscape.jsontransformer.audit.service.AuditService;
import com.finscape.jsontransformer.audit.utils.AuditUtils;
import com.finscape.jsontransformer.service.APIManagerService;
import com.finscape.jsontransformer.service.ChannelOperationService;
import com.finscape.jsontransformer.service.OfsService;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.jsontransformer.util.OsfCommonUtil;
import com.finscape.commonlib.dto.ChannelOperationDTO;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;

import io.swagger.v3.oas.annotations.Operation;

@RestController
@CrossOrigin
public class OfsController {
	
	private static Logger              logger = LoggerFactory.getLogger( OfsController.class );

    @Autowired
    private APIManagerService          genericService;

    @Autowired
    private AuditUtils                 auditUtils;
    
    @Autowired
    private AuditService auditService;
    
    @Autowired
    private ChannelOperationService channelOperationService;
    
	@Autowired
    ServiceDefinitionRepository repository;

	@Autowired
	private CommonUtil commonUtil;
	
	@Autowired
	private OsfCommonUtil OsfCommonUtil;
	
	 @Autowired
	 private OfsService           ofsService;
    
    @SuppressWarnings( "unchecked" )
    @PostMapping("/ofs/{serviceName}/{operationName}/{version}")
    @Operation
    public ResponseEntity< Object > executeOSFPost( 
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
        audit.setServiceType( ServiceType.JSON2JSON.toString());
       
        try
        {
            
			if (subscriptionKey.isPresent()) {
				logger.info("Subscription is valid");
				ResponseEntity<Object> subscriptionResponseEntity = validateSubscreiptionKey(audit, subscriptionKey.get(), serviceName, operationName);
				if (subscriptionResponseEntity != null) {
					if (subscriptionResponseEntity.getStatusCode() == HttpStatus.BAD_REQUEST) {
						return subscriptionResponseEntity;
					}
				}
			}
            
            String payloadTransaction = "";
            JSONParser parser = new JSONParser();
            JsonObject json= new JsonObject ();
            String object = "";
            if ( payload.isPresent() )
            {
                payloadTransaction = payload.get();
                object= OsfCommonUtil.convertPayloadAsJSONObject(payloadTransaction);
                logger.info("After Formating:" + object);
                
            }
			 
            if( json.get( "content" ) !=null)
            {
                json = json.getAsJsonObject( "content" );
            } 
            
            if( payload.isPresent())
            {
            	JsonElement jsonElement = JsonParser.parseString(payloadTransaction);
            	if (jsonElement.isJsonObject()) {
            		JsonObject jsonObject = jsonElement.getAsJsonObject();
            		if(jsonObject.has("userId")) 
            			audit.setUserId(jsonObject.get("userId").getAsString());
            		if(jsonObject.has("channelType")) 
            			audit.setChannelType(jsonObject.get("channelType").getAsString());
            		if(jsonObject.has("auditRefNo")) 
            			audit.setAuditRefNo(jsonObject.get("auditRefNo").getAsString());
            	} 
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
            audit.setDestinationRequest(object);
            audit.setDestinationRequestDate(new Date());
            
            auditUtils.auditPayloadHeaders( json, audit );
    		
            ServiceDefinitionDTO definition  = genericService.prepareDataObject( serviceName, operationName, Double.valueOf(version), audit );
            if ( definition != null )
            {
                String serviceID = definition.getServiceID();
                String operationID = definition.getOperationID();

                audit.setServiceID( serviceID );
                audit.setOperationID( operationID );
                
				if (definition.getDbParams() != null && definition.getDbParams().length() > 0) {
					JSONObject dbParamsJson = (JSONObject) parser.parse(definition.getDbParams());

					if (dbParamsJson != null && dbParamsJson.keySet().size() > 0) {
						for (Object key : dbParamsJson.keySet()) {
							json.addProperty(key.toString(), dbParamsJson.get(key.toString()).toString());
						}
					}
				}
                
                String isXMLInputFlag = commonUtil.isXMLInput(payloadTransaction);

                String backendSystem = definition.getBackendSystem().toString();
                ResponseEntity< String > responseEntityDummy = ofsService.executeV2( object, definition, audit, isXMLInputFlag );

                if ( backendSystem.equals( "FLEXCUBE" ) )
                {
                    responseEntity = new ResponseEntity<>( responseEntityDummy.getBody().toString(), null, HttpStatus.OK );
                }
                else if ( responseEntityDummy != null && responseEntityDummy.getStatusCode() == HttpStatus.ACCEPTED )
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
    		
            audit.setUrl(definition.getRequestUrl());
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
 
   
	private ResponseEntity< Object > validateSubscreiptionKey(AuditTrail audit, String subscriptionKey, String serviceName, String operationName) {
    	ChannelOperationDTO dataObject = channelOperationService.retrieveChannelDetails( subscriptionKey );
		HttpHeaders headers = new HttpHeaders();
		headers.set( "Content-Type", "application/json" );
    	if(dataObject!=null ) {
    		audit.setChannelName(dataObject.getChannelName());
			if (serviceName != null && serviceName.equals(dataObject.getServiceName()) 
				&& operationName != null && operationName.equals(dataObject.getOperationName() )   )
    	        {
    	            // Check validity
    	            Date expirationDate = getZeroTimeDate( dataObject.getExpirationDate() );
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
    
   

}
