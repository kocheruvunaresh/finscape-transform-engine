
package com.finscape.jsontransformer.aspect;

import java.util.Base64;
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
import com.finscape.jsontransformer.audit.service.AuditService;
import com.finscape.jsontransformer.audit.utils.AuditUtils;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.Json2JsonServiceDefinition;
import com.finscape.commonlib.model.Operation;
import com.finscape.commonlib.model.ServiceType;

//@Aspect
//@Component
public class Json2JsonServiceAspect
{
    private static final Logger        logger = LoggerFactory.getLogger( Json2JsonServiceAspect.class );

    @Autowired
    private AuditService               auditService;

    @Autowired
    private AuditUtils                 auditUtils;

  //  @Autowired
   // private ChannelOperationRepository channelOperationRepository;

   // @Autowired
   // private OperationRepository        operationRepository;

    private AuditTrail                 audit;

    @SuppressWarnings( "unchecked" )
//    @Around( value = "execution(* com.finscape.jsontransformer.controller.execution.APIManagerController.execute(..)) and args( authorization, subscriptionKey, payload, request, response )" )
    public Object aroundAdvice( ProceedingJoinPoint joinPoint,
                                @RequestHeader("Authorization") Optional<String> authorization,
                                @RequestHeader( "SubscriptionKey" ) Optional< String > subscriptionKey,
                                @RequestBody Optional< String > payload,  
                                HttpServletRequest request, 
                                HttpServletResponse response )
    {
        Object retval = null;
        audit = new AuditTrail();
        try
        {
            audit.setSourceRequestDate( new Date() );
            auditUtils.extractDataFromHeaders( request, audit );
            audit.setServiceType( ServiceType.JSON2JSON.toString() );

            /*if ( subscriptionKey.isPresent() )
            {
                audit.setSubscriptionKey( subscriptionKey.get() );
                ChannelOperation channelOperation = channelOperationRepository.findByApiKey( subscriptionKey.get() );
                if ( channelOperation != null )
                {
                    audit.setChannelName( channelOperation.getChannel().getChannelName() );
                }
            }*/

            long start = System.nanoTime();

            String methodName = joinPoint.getSignature().getName();

            retval = joinPoint.proceed();
            
            if ( retval != null && retval instanceof ResponseEntity )
            {
                ResponseEntity< String > responseEntity = ( ResponseEntity< String > ) retval;
                audit.setSourceResponse( responseEntity.getBody().toString() );
                audit.setSourceResponseDate( new Date() );
                audit.setResponseCode( responseEntity.getStatusCodeValue() );

                Long responseSize = responseEntity.getHeaders().getContentLength();
                if ( responseSize != null )
                    audit.setResponseSize( ( int ) responseEntity.getHeaders().getContentLength() );
                
                if(responseEntity.getStatusCodeValue()==200 || responseEntity.getStatusCodeValue()==201 || responseEntity.getStatusCodeValue()==202 || responseEntity.getStatusCodeValue()==203 || responseEntity.getStatusCodeValue()==204) {
                    audit.setStatus("SUCCESS");
                } else {
                    audit.setStatus("FAIL");
                }
                audit.setStatusDescription( responseEntity.getStatusCode().toString() );

            }

            long end = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );

            audit.setApiTime( apiTime );

            logger.info( "Execution of " + methodName + " took " + apiTime + " ms" );
            
            auditService.saveAudit( audit );
        }
        catch ( Throwable e )
        {
            e.printStackTrace();
        }
        return retval;

    }
    
    @SuppressWarnings( "unchecked" )
//    @Around( value = "execution(* com.finscape.jsontransformer.controller.execution.APIManagerController.executeDownload(..)) and args( authorization, subscriptionKey, payload, request, response )" )
    public Object aroundAdviceForDownload( ProceedingJoinPoint joinPoint,
                                @RequestHeader("Authorization") Optional<String> authorization,
                                @RequestHeader( "SubscriptionKey" ) Optional< String > subscriptionKey,
                                @RequestBody Optional< String > payload,  
                                HttpServletRequest request, 
                                HttpServletResponse response )
    {
        Object retval = null;
        audit = new AuditTrail();
        try
        {
            audit.setSourceRequestDate( new Date() );
            auditUtils.extractDataFromHeaders( request, audit );
            audit.setServiceType( ServiceType.JSON2JSON.toString() );

           /* if ( subscriptionKey.isPresent() )
            {
                audit.setSubscriptionKey( subscriptionKey.get() );
                ChannelOperation channelOperation = channelOperationRepository.findByApiKey( subscriptionKey.get() );
                if ( channelOperation != null )
                {
                    audit.setChannelName( channelOperation.getChannel().getChannelName() );
                }
            }*/

            long start = System.nanoTime();

            String methodName = joinPoint.getSignature().getName();

            retval = joinPoint.proceed();
            
            if ( retval != null && retval instanceof ResponseEntity )
            {
                ResponseEntity< byte[] > responseEntity = ( ResponseEntity< byte[] > ) retval;
                audit.setSourceResponse( Base64.getEncoder().encodeToString(  responseEntity.getBody() ) );
                audit.setSourceResponseDate( new Date() );
                audit.setResponseCode( responseEntity.getStatusCodeValue() );

                Long responseSize = responseEntity.getHeaders().getContentLength();
                if ( responseSize != null )
                    audit.setResponseSize( ( int ) responseEntity.getHeaders().getContentLength() );
                
                if(responseEntity.getStatusCodeValue()==200 || responseEntity.getStatusCodeValue()==201 || responseEntity.getStatusCodeValue()==202 || responseEntity.getStatusCodeValue()==203 || responseEntity.getStatusCodeValue()==204) {
                    audit.setStatus("SUCCESS");
                } else {
                    audit.setStatus("FAIL");
                }
                audit.setStatusDescription( responseEntity.getStatusCode().toString() );

            }

            long end = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );

            audit.setApiTime( apiTime );

            logger.info( "Execution of " + methodName + " took " + apiTime + " ms" );
            
            auditService.saveAudit( audit );
        }
        catch ( Throwable e )
        {
            e.printStackTrace();
        }
        return retval;

    }

    // Call received from Controller
    @SuppressWarnings( "unchecked" )
//    @Around( value = "execution(* com.finscape.jsontransformer.service.Json2JsonService.executeV2(..)) and args( payload, payloadHeaders, version, serviceId, operationId, serviceName, operationName , backendSystem, operation)" )
    public Object aroundAdvice( ProceedingJoinPoint joinPoint, String payload, JSONObject payloadHeaders, String version, String serviceId, String operationId, String serviceName, String operationName, String backendSystem, Operation operation )
    {
        Object retval = null;
        try
        {
            long start = System.nanoTime();

            audit.setApiId( operationName );
            audit.setServiceID( serviceId );
            audit.setOperationID( operationId );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );
            
            if ( payloadHeaders != null )
            {
                try {
					if ( payloadHeaders.containsKey("channelType") && payloadHeaders.get( "channelType" ).toString() != null )
					{
					    audit.setChannelName(payloadHeaders.get( "channelType" ).toString());
					}
				} catch (Exception e2) {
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
            }

            audit.setSourceRequest( payload );
            audit.setSourceRequestDate( new Date() );

            String methodName = joinPoint.getSignature().getName();

            long serviceStartTime = System.nanoTime();
            
            retval = joinPoint.proceed();
            
            long serviceEndTime = System.nanoTime();
            long serviceTime = TimeUnit.NANOSECONDS.toMillis( serviceEndTime - serviceStartTime );
            logger.info( "Execution of service took " + serviceTime + " ms" );
            audit.setServiceTime( serviceTime );
            
            long end = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );

            logger.info( "Execution of " + methodName + " took " + apiTime + " ms" );
        }
        catch ( Throwable e )
        {
            e.printStackTrace();
        }
        return retval;

    }
    
    @SuppressWarnings( "unchecked" )
//    @Around( value = "execution(* com.finscape.jsontransformer.service.Json2JsonService.executeDownload(..)) and args( payload, payloadHeaders, version, serviceId, operationId, serviceName, operationName , backendSystem, operation)" )
    public Object aroundAdviceForDownload( ProceedingJoinPoint joinPoint, String payload, JSONObject payloadHeaders, String version, String serviceId, String operationId, String serviceName, String operationName, String backendSystem, Operation operation )
    {
        Object retval = null;
        try
        {
            long start = System.nanoTime();

            audit.setApiId( operationName );
            audit.setServiceID( serviceId );
            audit.setOperationID( operationId );
            audit.setServiceName( serviceName );
            audit.setOperationName( operationName );

            audit.setSourceRequest( payload );
            audit.setSourceRequestDate( new Date() );

            String methodName = joinPoint.getSignature().getName();

            long serviceStartTime = System.nanoTime();
            
            retval = joinPoint.proceed();
            
            long serviceEndTime = System.nanoTime();
            long serviceTime = TimeUnit.NANOSECONDS.toMillis( serviceEndTime - serviceStartTime );
            logger.info( "Execution of service took {} ms", serviceTime );
            audit.setServiceTime( serviceTime );
            
            long end = System.nanoTime();
            long apiTime = TimeUnit.NANOSECONDS.toMillis( end - start );

            logger.info( "Execution of {} took {} ms", methodName, apiTime );
        }
        catch ( Throwable e )
        {
            e.printStackTrace();
        }
        return retval;

    }

    // Call will be send to 3rd party
//    @Around( value = "execution(* com.finscape.jsontransformer.service.DestinationService.execute(..)) and args( payload, serviceId, operationId, payloadHeaders, backendSystem, expectedType, jsonServiceDefinition)" )
    public Object aroundAdvice( ProceedingJoinPoint joinPoint, JSONObject payload, String serviceId, String operationId, JSONObject payloadHeaders, String backendSystem, String expectedType, Json2JsonServiceDefinition jsonServiceDefinition)
    {
        Object retval = null;
        try
        {
            String methodName = joinPoint.getSignature().getName();

            audit.setDestinationRequest( payload.toJSONString() );
            audit.setDestinationRequestDate( new Date() );
            audit.setServiceID( serviceId );
            audit.setOperationID( operationId );
            
            audit.setUrl( jsonServiceDefinition.getRequestUrl() );

            long start = System.nanoTime();
            
            retval = joinPoint.proceed();
            
            if ( retval != null && retval instanceof ResponseEntity )
            {
                ResponseEntity< String > responseEntity = ( ResponseEntity< String > ) retval;
                audit.setDestinationResponse( responseEntity.getBody().toString() );
                audit.setDestinationResponseDate( new Date() );
                audit.setBackendResponseCode( responseEntity.getStatusCodeValue() );
            }
            
            
            long end = System.nanoTime();
            long serviceTime = TimeUnit.NANOSECONDS.toMillis( end - start );
            audit.setServiceTime( serviceTime );

            logger.info( "Execution of " + methodName + " took " + serviceTime + " ms" );
        }
        catch ( Throwable e )
        {
            e.printStackTrace();
        }
        return retval;

    }

}
