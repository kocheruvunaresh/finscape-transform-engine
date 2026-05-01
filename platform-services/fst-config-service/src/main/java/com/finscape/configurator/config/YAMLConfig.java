package com.finscape.configurator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties
@ConfigurationProperties
public class YAMLConfig {
	private String apiGatewayUrl;
	
	private String apiTokenUrl;

	public String getApiTokenUrl() {
		return apiTokenUrl;
	}

	public void setApiTokenUrl(String apiTokenUrl) {
		this.apiTokenUrl = apiTokenUrl;
	}

	public String getApiGatewayUrl() {
		return apiGatewayUrl;
	}

	public void setApiGatewayUrl(String apiGatewayUrl) {
		this.apiGatewayUrl = apiGatewayUrl;
	}
	
	
}	
