
package com.finscape.jsontransformer.audit.utils;

import java.util.Date;
import java.util.Enumeration;

import jakarta.servlet.http.HttpServletRequest;

import org.apache.commons.lang3.StringUtils;
import org.apache.tomcat.util.codec.binary.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.google.gson.JsonObject;
import com.finscape.commonlib.model.AuditTrail;

@Component
public class AuditUtils
{
    private final static Logger logger = LoggerFactory.getLogger( AuditUtils.class );
    
    private final String NEW_LINE_SEPARATOR = "\n";

    public void extractDataFromHeaders( HttpServletRequest request, AuditTrail audit )
    {
        audit.setMethod( request.getMethod() );
        audit.setApiRegion( request.getRequestURL().toString() );
        audit.setRequestSize( request.getContentLength() );

        String remoteAddress = request.getHeader( "proxied-remote-address" );
        if( !StringUtils.isBlank( remoteAddress ) ) {
            audit.setIpAddress( remoteAddress );
    	} else {
            audit.setIpAddress( request.getRemoteAddr().toString() );
        }
		try {
			String tokenValue = request.getHeader(HttpHeaders.AUTHORIZATION);
			logger.info("tokenValue = {}", tokenValue);
			if (tokenValue != null) {
				String pair = new String(Base64.decodeBase64(tokenValue.substring(6)));
				String userName = pair.split(":")[0];
				audit.setUserId(userName);
			}
		} catch (Exception e) {
		}
        //print( request );
    }

    private void print( HttpServletRequest request )
    {
        StringBuffer strLog = new StringBuffer();
        strLog.append( "................ API ......  " + NEW_LINE_SEPARATOR );
        strLog.append( "Method: " + request.getMethod() + NEW_LINE_SEPARATOR  );
        strLog.append( "URL: " + request.getRequestURL() + NEW_LINE_SEPARATOR );
        strLog.append( "Host Remote: " + request.getRemoteHost() + NEW_LINE_SEPARATOR );
        strLog.append( "Remote Address :: " + request.getRemoteAddr() + NEW_LINE_SEPARATOR );
        strLog.append( "Remote Host :: " + request.getRemoteHost() + NEW_LINE_SEPARATOR );
        strLog.append( "Remote Port :: " + request.getRemotePort() + NEW_LINE_SEPARATOR );
        strLog.append( "Remote User :: " + request.getRemoteUser() + NEW_LINE_SEPARATOR );
        strLog.append( "----- MAP ----" + NEW_LINE_SEPARATOR );
        request.getParameterMap().forEach( ( key, value ) -> {
            for ( int n = 0; n < value.length; n++ )
            {
                strLog.append( "Key:" + key + " Value: " + value[n] + NEW_LINE_SEPARATOR );
            }
        } );
        strLog.append( NEW_LINE_SEPARATOR + "----- Headers ----" + NEW_LINE_SEPARATOR );
        Enumeration< String > nameHeaders = request.getHeaderNames();
        while ( nameHeaders.hasMoreElements() )
        {
            String name = nameHeaders.nextElement();
            Enumeration< String > valueHeaders = request.getHeaders( name );
            while ( valueHeaders.hasMoreElements() )
            {
                String value = valueHeaders.nextElement();
                strLog.append( "Key:" + name + " Value: " + value + NEW_LINE_SEPARATOR );
            }
        }
        logger.debug( strLog.toString() );
    }
    
    public void auditPayloadHeaders( JsonObject payloadHeaders, AuditTrail audit )
    {
        try
        {
            if ( payloadHeaders.get( "channelType" )!=null && payloadHeaders.get( "channelType" ).toString() != null )
            {
                audit.setChannelType( payloadHeaders.get( "channelType" ).getAsString());
            }
        }
        catch ( Exception e1 )
        {
            audit.setChannelType( "" );
        }
        try
        {
            if ( payloadHeaders.get( "userName" )!=null  && payloadHeaders.get( "userName" ).toString() != null )
            {
                audit.setUserId( payloadHeaders.get( "userName" ).getAsString());
            }
        }
        catch ( Exception e )
        {
            audit.setUserId( "" );
        }

        try
        {
            if ( payloadHeaders.get( "auditRefNo" )!=null && payloadHeaders.get( "auditRefNo" ).toString() != null )
            {
                audit.setAuditRefNo( payloadHeaders.get( "auditRefNo" ).getAsString());
            }
        }
        catch ( Exception e )
        {
            audit.setAuditRefNo( "" );
        }
        
        
        
        
    }
    
    public void auditResponseEntity( ResponseEntity< Object > responseEntity, AuditTrail audit )
    {
        try {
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
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    }
    
    public void auditResponseEntityByte( ResponseEntity< byte[] > responseEntity, AuditTrail audit )
    {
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

}
