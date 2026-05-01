package com.finscape.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Finscape Transform Engine - Service Discovery
 *
 * @author Naresh
 * @company Finscape Technologies
 */
@SpringBootApplication
@EnableEurekaServer
public class FstDiscoveryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FstDiscoveryServiceApplication.class, args);
    }

}
