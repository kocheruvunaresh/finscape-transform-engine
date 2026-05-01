package com.finscape.configurator.cache;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class CacheClearTask
{
    private static final Logger logger = LoggerFactory.getLogger( CacheClearTask.class );
    
    @Autowired
    private RedisTemplate< String, Object > redisTemplate;

    public void removeServiceDefinition( String applicationServiceName, String operationName, Double version, String serviceType )
    {
        String pattern = serviceType + "ServiceDetails::retrieve"+serviceType+"ServiceDetails" + applicationServiceName + operationName + String.valueOf( version );
        try
        {
            Set< byte[] > keys = redisTemplate.getConnectionFactory().getConnection().keys( pattern.getBytes() );
            logger.info( "Total keys matching pattern \'{}\' identified in redis cache = {}", pattern, keys.size() );
            for ( byte[] bs : keys )
            {
                String key = new String( bs );

                Long isDeleted = redisTemplate.getConnectionFactory().getConnection().del( bs );
                if ( isDeleted != null && isDeleted == 1 )
                {
                    logger.info( "Key \'{}\' deleted from Cache = {}", key, isDeleted );
                }
                else
                {
                    logger.info( "Unable to delete Key \'{}\' from Cache" );
                }
            }
        }
        catch ( Exception e )
        {
            logger.error( "Exception while removing cache for key \'{}\'. Reason - ", pattern, e );
        }
    }

    public void removeServiceDetails( String applicationServiceName, String serviceType )
    {
        String pattern = serviceType + "ServiceDetails::retrieve"+serviceType+"ServiceDetails" + applicationServiceName+"*";
        try
        {
            Set< byte[] > keys = redisTemplate.getConnectionFactory().getConnection().keys( pattern.getBytes() );
            logger.info( "Total keys matching pattern \'{}\' identified in redis cache = {}", pattern, keys.size() );
            for ( byte[] bs : keys )
            {
                String key = new String( bs );

                Long isDeleted = redisTemplate.getConnectionFactory().getConnection().del( bs );
                if ( isDeleted != null && isDeleted == 1 )
                {
                    logger.info( "Key \'{}\' deleted from Cache = {}", key, isDeleted );
                }
                else
                {
                    logger.info( "Unable to delete Key \'{}\' from Cache" );
                }
            }
        }
        catch ( Exception e )
        {
            logger.error( "Exception while removing cache for key \'{}\'. Reason - ", pattern, e );
        }
    }
    
    public void removeChannelDetails ( )
    {
        String pattern = "ChannelOperationByKey::retrieveChannelDetails*";
        try
        {
            Set< byte[] > keys = redisTemplate.getConnectionFactory().getConnection().keys( pattern.getBytes() );
            logger.info( "Total keys matching pattern \'{}\' identified in redis cache = {}", pattern, keys.size() );
            for ( byte[] bs : keys )
            {
                String key = new String( bs );

                Long isDeleted = redisTemplate.getConnectionFactory().getConnection().del( bs );
                if ( isDeleted != null && isDeleted == 1 )
                {
                    logger.info( "Key \'{}\' deleted from Cache = {}", key, isDeleted );
                }
                else
                {
                    logger.info( "Unable to delete Key \'{}\' from Cache" );
                }
            }
        }
        catch ( Exception e )
        {
            logger.error( "Exception while removing cache for key \'{}\'. Reason - ", pattern, e );
        }
    }
    
    public void removeStaticPropertyDetails ( )
    {
        String patterns[] = { "fetchPropertyDetails*" };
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
    
    public void removeIPWhiteListDetails ( )
    {
        String patterns[] = { "IPWhitelistDetails*" };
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
    
    public void removeBillersFromCache ( )
    {
        String patterns[] = { "biller_details*", "service_biller_details*" };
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
    
    public void removeTransferTypeFromCache ( )
    {
        String patterns[] = { "transfertype_details*", "service_biller_details*" };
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

    public void removeBasicAuthDetailsFromCache ( )
    {
        String patterns[] = { "BasicAuthCredentials*" };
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
    
    public void removeRoleDetailsFromCache ( )
    {
        String patterns[] = { "RoleDetails*" };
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
