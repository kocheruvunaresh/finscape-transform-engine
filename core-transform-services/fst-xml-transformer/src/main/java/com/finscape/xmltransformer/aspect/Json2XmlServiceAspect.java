
package com.finscape.xmltransformer.aspect;

import java.util.Date;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.aspectj.lang.ProceedingJoinPoint;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finscape.xmltransformer.audit.service.AuditService;
import com.finscape.xmltransformer.audit.utils.AuditUtils;
import com.finscape.xmltransformer.exception.CustomErrorResponse;
import com.finscape.xmltransformer.exception.NotFoundException;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.JsonToXML;
import com.finscape.commonlib.model.Operation;
import com.finscape.commonlib.model.ServiceDefinition;
import com.finscape.commonlib.model.ServiceType;

//@Aspect
//@Component
public class Json2XmlServiceAspect
{
    private static final Logger        logger = LoggerFactory.getLogger( Json2XmlServiceAspect.class );

    @Autowired
    private AuditService               auditService;

    @Autowired
    private AuditUtils                 auditUtils;

    private AuditTrail                 audit;

    @Autowired
    private ObjectMapper               objectMapper;

    private Long                       apiStart;

    private Long                       apiEnd;

    @SuppressWarnings( "unchecked" )
//    @Around( value = "execution(* com.finscape.xmltransformer.controller.APIManagerController.*(..)) and args(  authorization, subscriptionKey, payload, request, response  )" )
    public Object aroundAdvice( ProceedingJoinPoint joinPoint, 
            @RequestHeader("Authorization") Optional<String> authorization,
            @RequestHeader("SubscriptionKey") Optional<String> subscriptionKey,
            @RequestBody Optional<String> payload,
            HttpServletRequest request, 
            HttpServletResponse response ) throws Throwable
    {
        Object retVal = null;
        String methodName = joinPoint.getSignature().getName();

        apiStart = System.nanoTime();
        audit = new AuditTrail();
        audit.setSourceRequestDate( new Date() );
        auditUtils.extractDataFromHeaders( request, audit );
        audit.setServiceType( ServiceType.JSON2XML.toString() );

        /*if(subscriptionKey.isPresent()) {
		    ChannelOperation channelOperation  = channelOperationRepository.findByApiKey( subscriptionKey.get() );
            if ( channelOperation != null )
            {
            	audit.setChannelName( channelOperation.getChannel().getChannelName() );
            }
	    }*/
        retVal = joinPoint.proceed();

        if ( retVal != null && retVal instanceof ResponseEntity )
        {
            ResponseEntity< String > responseEntity = ( ResponseEntity< String > ) retVal;
            audit.setSourceResponse( responseEntity.getBody().toString() );
            audit.setSourceResponseDate( new Date() );
            audit.setResponseCode( responseEntity.getStatusCode().value() );

            Long responseSize = responseEntity.getHeaders().getContentLength();
            if ( responseSize != null )
                audit.setResponseSize( ( int ) responseEntity.getHeaders().getContentLength() );

            if(responseEntity.getStatusCode().value()==200 || responseEntity.getStatusCode().value()==201 || responseEntity.getStatusCode().value()==202 || responseEntity.getStatusCode().value()==203 || responseEntity.getStatusCode().value()==204) {
                audit.setStatus("SUCCESS");
            } else {
                audit.setStatus("FAIL");
            }
            audit.setStatusDescription( responseEntity.getStatusCode().toString() );
        }

        try
        {
            apiEnd = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEnd - apiStart );

            audit.setApiTime( apiTime );

            logger.info( "Execution of {} took {} ms", methodName, apiTime );
            logger.info( audit.toString() );

            if ( audit != null )
                auditService.saveAudit( audit );
        }
        catch ( Exception e )
        {
            logger.error( "Failed to save audit. Reason - {}", e );
            e.printStackTrace();
        }

        return retVal;
    }

//    @AfterThrowing( pointcut = "execution(* com.finscape.xmltransformer.controller.APIManagerController.*(..))", throwing = "ex" )
    public void logError( Exception ex )
    {
        try
        {
            apiEnd = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEnd - apiStart );
            
            audit.setStatus( ex.getMessage() );
            audit.setStatusDescription( ex.getMessage() );

            audit.setApiTime( apiTime );

            logger.info( audit.toString() );

            if ( audit != null )
                auditService.saveAudit( audit );
        }
        catch ( Exception e )
        {
            logger.error( "Failed to save audit. Reason - {}", e );
            e.printStackTrace();
        }
        
        ex.printStackTrace();
    }
    

    @SuppressWarnings( "unchecked" )
//    @Around( value = "execution(* com.finscape.xmltransformer.service.JsonXmlService.*(..)) and args( payload, service, operationDBObj, payloadHeaders, fullPayload)" )
    public Object aroundAdviceForService( ProceedingJoinPoint joinPoint, String payload, ServiceDefinition service, Optional<Operation> operationDBObj, JSONObject payloadHeaders,String fullPayload ) throws Throwable
    {
        Object retVal = null;
        long start = System.nanoTime();
        String methodName = joinPoint.getSignature().getName();

        if ( payloadHeaders != null )
        {
            String operationName = payloadHeaders.get( "operationName" ).toString();
            String serviceName = payloadHeaders.get( "serviceName" ).toString();
            try {
				if ( payloadHeaders.containsKey("channelType") && payloadHeaders.get( "channelType" ).toString() != null )
				{
				    audit.setChannelName(payloadHeaders.get( "channelType" ).toString());
				}
			} catch (Exception e1) {
			    audit.setChannelName("");
			}
            try {
				if ( payloadHeaders.containsKey("userName") && payloadHeaders.get( "userName" ).toString() != null )
				{
				    audit.setUserId(payloadHeaders.get( "userName" ).toString());
				}
			} catch (Exception e) {
			    audit.setUserId("");
			}
            
            audit.setApiId( operationName );
            audit.setServiceID( service.getServiceID() );
            audit.setOperationID( operationDBObj.get().getOperationId() );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );

            audit.setSourceRequest( fullPayload );
            audit.setSourceRequestDate( new Date() );

            retVal = joinPoint.proceed();
            if ( retVal != null && retVal instanceof ResponseEntity )
            {
                ResponseEntity< String > responseEntity = ( ResponseEntity< String > ) retVal;
                audit.setSourceResponse( responseEntity.getBody().toString() );
                audit.setSourceResponseDate( new Date() );
                audit.setResponseCode( responseEntity.getStatusCode().value() );

                Long responseSize = responseEntity.getHeaders().getContentLength();
                if ( responseSize != null )
                    audit.setResponseSize( ( int ) responseEntity.getHeaders().getContentLength() );
                
                if(responseEntity.getStatusCode().value()==200 || responseEntity.getStatusCode().value()==201 || responseEntity.getStatusCode().value()==202 || responseEntity.getStatusCode().value()==203 || responseEntity.getStatusCode().value()==204) {
                    audit.setStatus("SUCCESS");
                } else {
                    audit.setStatus("FAIL");
                }
                audit.setStatusDescription( responseEntity.getStatusCode().toString() );
            }
        }

        long end = System.nanoTime();
        long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );

        logger.info( "Execution of " + methodName + " took " + apiTime + " ms" );
        return retVal;
    }

    // Call will be send to 3rd party
//    @Around( value = "execution(* com.finscape.xmltransformer.service.DestinationService.*(..)) and args( jsonMapping, transformedString )" )
    public Object aroundAdvice( ProceedingJoinPoint joinPoint, JsonToXML jsonMapping, String transformedString ) throws Throwable
    {
        Object retval = null;

        String methodName = joinPoint.getSignature().getName();
        audit.setDestinationRequest( transformedString );
        audit.setDestinationRequestDate( new Date() );
        
        audit.setUrl( jsonMapping.getServiceUrl() );

        long start = System.nanoTime();

        retval = joinPoint.proceed();
        if ( retval != null && retval instanceof String )
        {
            audit.setDestinationResponse( retval.toString() );
            audit.setDestinationResponseDate( new Date() );
        }

        long end = System.nanoTime();
        long serviceTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        audit.setServiceTime( serviceTime );

        logger.info( "Execution of " + methodName + " took " + serviceTime + " ms" );
        return retval;

    }

    @SuppressWarnings( "unchecked" )
//    @Around( value = "execution(* com.finscape.xmltransformer.exception.GlobalExceptionHandler.*(..)) and args( notFoundException )" )
    public Object aroundAdviceExceptionHandler( ProceedingJoinPoint joinPoint, NotFoundException notFoundException ) throws Throwable
    {
        String methodName = joinPoint.getSignature().getName();
        Object retVal = joinPoint.proceed();
        if ( retVal != null )
        {
            ResponseEntity< CustomErrorResponse > responseEntity = ( ResponseEntity< CustomErrorResponse > ) retVal;
            if ( responseEntity != null )
            {
                CustomErrorResponse errorResponse = responseEntity.getBody();
                String jsonString = objectMapper.convertValue( errorResponse, JSONObject.class ).toJSONString().toString();

                audit.setSourceResponse( jsonString );
                audit.setSourceResponseDate( new Date() );
                audit.setResponseCode( responseEntity.getStatusCode().value() );

                Long responseSize = responseEntity.getHeaders().getContentLength();
                if ( responseSize != null )
                    audit.setResponseSize( ( int ) responseEntity.getHeaders().getContentLength() );

                if(responseEntity.getStatusCode().value()==200 || responseEntity.getStatusCode().value()==201 || responseEntity.getStatusCode().value()==202 || responseEntity.getStatusCode().value()==203 || responseEntity.getStatusCode().value()==204) {
                    audit.setStatus("SUCCESS");
                } else {
                    audit.setStatus("FAIL");
                }
                audit.setStatusDescription( responseEntity.getStatusCode().toString() );

                apiEnd = System.nanoTime();
                long apiTime = TimeUnit.NANOSECONDS.toMillis( apiEnd - apiStart );

                audit.setApiTime( apiTime );

                logger.info( "Execution of {} took {} ms", methodName, apiTime );
                logger.info( audit.toString() );

                try
                {
                    if ( audit != null )
                        auditService.saveAudit( audit );
                }
                catch ( Exception e )
                {
                    e.printStackTrace();
                }

            }
        }
        return retVal;
    }
}
