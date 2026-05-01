package com.finscape.commonlib.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
@Getter
@Setter
@ToString
public class ServiceOperation {
	
	@JsonProperty("operationId")
	private String operationId;
	
	@JsonProperty("operatonName")
	private String operationName;
	
	@JsonProperty("serviceName")
	private String serviceName;
	
	@JsonProperty("serviceId")
	private String serviceId;
	
	@JsonProperty("channelId")
	private String channelId;
	
	@JsonProperty("apiKey")
	private String apiKey;
}
