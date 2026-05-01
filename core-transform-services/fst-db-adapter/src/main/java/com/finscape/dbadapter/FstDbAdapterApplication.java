package com.finscape.dbadapter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Finscape Transform Engine - Database Adapter Service
 * Executes SQL queries (SELECT/INSERT/DELETE/PROCEDURE) via JSON API.
 *
 * @author Naresh
 * @company Finscape Technologies
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableCaching
public class FstDbAdapterApplication {

    public static void main(String[] args) {
        SpringApplication.run(FstDbAdapterApplication.class, args);
    }

}
