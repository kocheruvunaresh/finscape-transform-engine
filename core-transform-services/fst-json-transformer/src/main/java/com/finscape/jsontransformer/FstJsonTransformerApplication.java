package com.finscape.jsontransformer;

import org.modelmapper.ModelMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.web.client.RestTemplate;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

/**
 * Finscape Transform Engine - JSON to JSON Transformer
 * Transforms JSON payloads using FreeMarker templates and service definitions.
 *
 * @author Naresh
 * @company Finscape Technologies
 */
@SpringBootApplication(scanBasePackages = "com.finscape")
@EnableDiscoveryClient
@EnableCaching
@EnableJpaRepositories(basePackages = {"com.finscape.jsontransformer", "com.finscape.commonlib"})
@EntityScan(basePackages = {"com.finscape.jsontransformer", "com.finscape.commonlib"})
@OpenAPIDefinition(info = @Info(
    title = "FST JSON Transformer API",
    version = "1.0",
    description = "Finscape JSON to JSON Transformation Service"
))
public class FstJsonTransformerApplication {

    @Bean
    public ModelMapper modelMapper() {
        return new ModelMapper();
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    public static void main(String[] args) {
        SpringApplication.run(FstJsonTransformerApplication.class, args);
    }

}
