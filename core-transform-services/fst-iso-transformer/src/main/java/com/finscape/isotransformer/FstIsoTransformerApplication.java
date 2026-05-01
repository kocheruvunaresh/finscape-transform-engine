package com.finscape.isotransformer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Finscape Transform Engine - ISO 8583 Protocol Listener
 * Listens for and processes ISO 8583 financial messages using jPOS.
 *
 * @author Naresh
 * @company Finscape Technologies
 */
@SpringBootApplication
public class FstIsoTransformerApplication {

    public static void main(String[] args) {
        SpringApplication.run(FstIsoTransformerApplication.class, args);
    }

}
