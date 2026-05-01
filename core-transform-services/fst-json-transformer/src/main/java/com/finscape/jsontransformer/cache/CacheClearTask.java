package com.finscape.jsontransformer.cache;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class CacheClearTask
{
    private static final Logger logger = LoggerFactory.getLogger( CacheClearTask.class );
    
    @Autowired
    private RedisTemplate< String, Object > redisTemplate;
    
    @EventListener( classes = ApplicationStartedEvent.class )
    public void listenToStart( ApplicationStartedEvent event )
    {
		String patterns[] = { "JSONAdapterServiceDetails*", "ChannelOperationByKey*", "fetchPropertyDetails*",
				"IPWhitelistDetails*", "transfertype_details*", "biller_details*", "service_biller_details*",
				"BasicAuthCredentials*",  "ISOAdapterServiceDetails*" , "OrchestrationServiceDetails*"};
		 for ( String pattern : patterns )
        {
            try
            {
                Set< byte[] > keys = redisTemplate.getConnectionFactory().getConnection().keys( pattern.getBytes() );
                logger.info( "Total keys matching pattern \'{}\' identified in redis cache = {}", pattern, keys.size() );
                for ( byte[] bs : keys )
                {
                    String key = new String( bs );
                    Long isDeleted = redisTemplate.getConnectionFactory().getConnection().del( bs );
                    if( isDeleted != null && isDeleted == 1 )
                    {
                        logger.info( "Key \'{}\' deleted from Cache = {}", key, isDeleted );
                    }
                    else
                    {
                        logger.info( "Unable to delete Key \'{}\' from Cache"  );
                    }
                }                
            }
            catch ( Exception e )
            {
                logger.error( "Exception while removing cache for key \'{}\'. Reason - ", pattern, e );
            }
        }
    }

}
