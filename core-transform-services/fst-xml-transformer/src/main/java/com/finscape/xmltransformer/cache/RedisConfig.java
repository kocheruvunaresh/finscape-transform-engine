package com.finscape.xmltransformer.cache;

import java.io.IOException;
import java.time.Duration;

import javax.cache.CacheManager;
import javax.cache.Caching;

import org.redisson.config.Config;
import org.redisson.jcache.configuration.RedissonConfiguration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.jedis.JedisClientConfiguration;
import org.springframework.data.redis.connection.jedis.JedisClientConfiguration.JedisClientConfigurationBuilder;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericToStringSerializer;

import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.grid.jcache.JCacheProxyManager;

@Configuration
public class RedisConfig
{

    @Value( "${spring.redis.host}" )
    private String  redisHost;

    @Value( "${spring.redis.port}" )
    private Integer redisPort;

    @Value( "${spring.redis.password}" )
    private String redisPass;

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
        template.setValueSerializer( new GenericToStringSerializer< Object >( Object.class ) );
        return template;
    }

	@Bean
	public Config config() throws IOException {
		Config config = new Config();
		config.useSingleServer().setAddress("redis://" + redisHost + ":" + redisPort);
		if (redisPass != null && redisPass.length() > 0) {
			config.useSingleServer().setPassword(redisPass);
		}
		return config;
	}

	@Bean(name = "springCM")
	public CacheManager cacheManager(Config config) {
		CacheManager manager = Caching.getCachingProvider().getCacheManager();
		manager.createCache("cache", RedissonConfiguration.fromConfig(config));
		return manager;
	}

	@Bean
	ProxyManager<String> proxyManager(CacheManager cacheManager) {
		return new JCacheProxyManager<>(cacheManager.getCache("cache"));
	}
}