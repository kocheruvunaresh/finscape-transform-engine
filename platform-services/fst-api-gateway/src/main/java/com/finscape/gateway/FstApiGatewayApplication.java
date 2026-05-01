package com.finscape.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Finscape Transform Engine - API Gateway
 * Spring Cloud Gateway replacing Netflix Zuul.
 * Handles routing, authentication, IP whitelisting, and rate limiting.
 *
 * @author Naresh
 * @company Finscape Technologies
 */
@SpringBootApplication
@EnableDiscoveryClient
public class FstApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(FstApiGatewayApplication.class, args);
    }

}
