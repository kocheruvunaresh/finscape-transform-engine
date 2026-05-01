package com.finscape.xmltransformer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.CacheResolver;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import com.finscape.xmltransformer.cache.CustomCacheErrorHandler;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.annotations.info.Info;

@SpringBootApplication

@EnableFeignClients
@EnableAutoConfiguration
@EnableJpaRepositories
@EnableCaching
@OpenAPIDefinition(info = @Info(title = "API Manager JsonToXml APIs", version = "1.0", description = "API v1.0"))
public class FstXmlTransformerApplication extends SpringBootServletInitializer implements CachingConfigurer {

    public static void main(String[] args) {
        SpringApplication.run(FstXmlTransformerApplication.class, args);
        System.out.println("Fst Xml Transformer Application Started");
    }
	
    @Override
	public CacheManager cacheManager() {
		return null;
	}

	@Override
	public CacheResolver cacheResolver() {
		return null;
	}

	@Override
	public KeyGenerator keyGenerator() {
		return null;
	}

	@Override
	public CacheErrorHandler errorHandler() {
		return new CustomCacheErrorHandler();
	}
	
	@Bean
	public OpenAPI customOpenAPI(@Value("${springdoc.version}") String appVersion) {
		return new OpenAPI().components(new Components())
				.info(new io.swagger.v3.oas.models.info.Info().title("JsontoXML API").version(appVersion)
						.license(new License().name("Apache 2.0").url("http://springdoc.org")));
	}
	
}


