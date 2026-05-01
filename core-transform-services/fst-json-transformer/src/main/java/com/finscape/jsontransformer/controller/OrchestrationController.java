package com.finscape.jsontransformer.controller;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.bind.annotation.RestController;

import com.google.gson.JsonObject;
import com.finscape.jsontransformer.audit.service.AuditService;
import com.finscape.jsontransformer.audit.utils.AuditUtils;
import com.finscape.jsontransformer.service.ChannelOperationService;
import com.finscape.jsontransformer.service.OrchestrationService;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.commonlib.dto.ChannelOperationDTO;
import com.finscape.commonlib.dto.OrchestrationDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;

import io.swagger.v3.oas.annotations.Operation;

/**
 * @author Naresh
 */
@RestController
@CrossOrigin
public class OrchestrationController
{
    private static Logger              logger = LoggerFactory.getLogger( OrchestrationController.class );

    @Autowired
    private OrchestrationService          genericService;
    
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
    
    @PostMapping("/api/{serviceName}/{operationName}/{version}")
    @Operation
    public ResponseEntity< Object > executePost( 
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
				}
			}
            
            String payloadTransaction = "";
            if ( payload.isPresent() )
            {
                payloadTransaction = payload.get();
            }

            JsonObject json= commonUtil.convertPayloadAsJSONObject(payloadTransaction);

            if( json.get( "content" )!=null )
            {
                json =  json.getAsJsonObject( "content" );
            } 
            
    		audit.setApiId( operationName );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            audit.setSourceRequest( payloadTransaction );
            audit.setSourceRequestDate( new Date() );
            
            auditUtils.auditPayloadHeaders( json, audit );
        	 
			List<OrchestrationDTO> list = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version));
			
			System.out.println("list == " + list.size());
			if (list != null && list.size() > 0 ) {

				ResponseEntity<String> responseEntityDummy = genericService.executeOrchestration(serviceName, operationName, Double.valueOf(version),list, payloadTransaction, audit);

				HttpHeaders headers = new HttpHeaders();
				headers.set("Content-Type", "application/json");
				responseEntity = new ResponseEntity<>(responseEntityDummy.getBody(), headers, responseEntityDummy.getStatusCode());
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

	private ResponseEntity< Object > validateSubscriptionKey(AuditTrail audit, String subscriptionKey, String serviceName, String version, String operationName) {
    	try {
    		HttpHeaders headers = new HttpHeaders();
			headers.set( "Content-Type", "application/json" );
			
			ChannelOperationDTO channelOperationDTO = channelOperationService.retrieveChannelDetails( subscriptionKey );
			
			if(channelOperationDTO!=null && "Y".equals(channelOperationDTO.getIpWhitelistFlag())) {
				OrchestrationDTO definition=new OrchestrationDTO();
				List<OrchestrationDTO> list = genericService.prepareDataObject(serviceName, operationName, Double.valueOf(version));
				if(list!=null && list.size()>0) {
					definition = list.get(0);
				}
				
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
							if (whitelistEntity.getServiceId() != null && whitelistEntity.getServiceId().length() > 0) {
								serviceFlag = false;
								operationFlag = false;
								if (definition.getServiceID().equals(whitelistEntity.getServiceId())) {
									serviceFlag = true;
									operationFlag = true;
								}
							}
							
							if (whitelistEntity.getOperationId() != null && whitelistEntity.getOperationId().length() > 0) {
								operationFlag = false;
								if (definition.getOperationID().equals(whitelistEntity.getOperationId())) {
									operationFlag = true;
								}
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