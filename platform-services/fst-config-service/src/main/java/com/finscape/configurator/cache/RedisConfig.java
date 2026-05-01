package com.finscape.configurator.cache;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.jedis.JedisClientConfiguration;
import org.springframework.data.redis.connection.jedis.JedisClientConfiguration.JedisClientConfigurationBuilder;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;

@Configuration
public class RedisConfig
{

    @Value( "${spring.redis.host}" )
    private String  redisHost;

    @Value( "${spring.redis.port}" )
    private Integer redisPort;

    @Value( "${spring.redis.password}" )
    private String  redisPass;

    @Bean
    public JedisConnectionFactory jedisConnectionFactory()
    {

        RedisStandaloneConfiguration redisStandaloneConfiguration = new RedisStandaloneConfiguration();
        redisStandaloneConfiguration.setHostName( redisHost );
        redisStandaloneConfiguration.setPort( redisPort );
        if ( redisPass != null )
        {
            redisStandaloneConfiguration.setPassword( redisPass );
        }

        JedisClientConfigurationBuilder jedisClientConfiguration = JedisClientConfiguration.builder();
        jedisClientConfiguration.connectTimeout( Duration.ofSeconds( 60 ) );// 60s connection timeout

        JedisConnectionFactory jedisConFactory = new JedisConnectionFactory( redisStandaloneConfiguration, jedisClientConfiguration.build() );

        return jedisConFactory;
    }

    @Bean
    public RedisTemplate< String, Object > redisTemplate()
    {
        final RedisTemplate< String, Object > template = new RedisTemplate<>();
        template.setConnectionFactory( jedisConnectionFactory() );
        template.setValueSerializer( new GenericJackson2JsonRedisSerializer() );
        return template;
    }
}