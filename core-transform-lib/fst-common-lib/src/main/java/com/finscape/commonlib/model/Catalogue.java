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
public class Catalogue {
	
	@JsonProperty("id")
	private Integer id;
	
	@JsonProperty("groupId")
	private Integer groupId;
	
	@JsonProperty("categoryId")
	private Integer categoryId;
	
	@JsonProperty("name")
	private String name;
	
	@JsonProperty("description")
	private String description;
	
	@JsonProperty("operationId")
	private String operationId;
	
	@JsonProperty("operationName")
	private String operationName;
	
	@JsonProperty("serviceName")
	private String serviceName;
	
	@JsonProperty("serviceId")
	private String serviceId;
	
	@JsonProperty("channelId")
	private String channelId;
	
	@JsonProperty("apiKey")
	private String apiKey;
	
	@JsonProperty("clientId")
	private String clientId;
	
	@JsonProperty("clientSecret")
	private String clientSecret;
	
	@JsonProperty("longDesc")
	private String longDesc;
	
	@JsonProperty("swaggerLink")
	private String swaggerLink;
	
	@JsonProperty("tokenUrl")
	private String tokenUrl;
	
	@JsonProperty("adapterType")
	private String adapterType;
	
	@JsonProperty("requestJson")
	private String requestJson;
	
	@JsonProperty("expiryDate")
	private String expiryDate;
}
