
package com.finscape.configurator.security;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CrossOriginFilter implements Filter
{
    private static final Logger log = LoggerFactory.getLogger( CrossOriginFilter.class );

    @Override
    public void init( FilterConfig filterConfig ) throws ServletException
    {

        // Called by the web container to indicate to a filter that it is being
        // placed into service.
        // We do not want to do anything here.
    }

    @Override
    public void doFilter( ServletRequest req, ServletResponse resp, FilterChain chain ) throws IOException, ServletException
    {

        log.info( "Applying CORS filter" );
        HttpServletResponse response = ( HttpServletResponse ) resp;
        response.setHeader( "Access-Control-Allow-Origin", "*" );
        response.setHeader( "Access-Control-Allow-Methods", "POST, GET, OPTIONS, DELETE" );
        response.setHeader("Access-Control-Request-Headers", "*");
        response.setHeader("Access-Control-Response-Headers", "*");
        response.setHeader( "Access-Control-Max-Age", "0" );
        chain.doFilter( req, resp );
    }

    @Override
    public void destroy()
    {

        // Called by the web container to indicate to a filter that it is being
        // taken out of service.
        // We do not want to do anything here.
    }
}
