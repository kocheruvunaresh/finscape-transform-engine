package com.finscape.configurator.config;

import java.util.Map;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Component
@ConfigurationProperties("configtemplatemapping")
@Setter
@Getter
@Data
public class ServicesConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger(ServicesConfig.class);

	@PostConstruct
	public void init() {
		LOGGER.info("ServicesConfig - {}", this);
	}

	private String dir;

	private String url;

	private String template;

	private Map<String, String> headers;

	private String jsonSwaggerTemplate;

	private String isoSwaggerTemplate;

	private String orchestrationSwaggerTemplate;

	private String xmlSwaggerTemplate;

	private String dbSwaggerTemplate;

	private String jsonURL;

	private String xmlURL;

	private String dbURL;

	private String noAuthGatewayURL;

	private String oAuthGatewayURL;

	private String basicAuthGatewayURL;

}
