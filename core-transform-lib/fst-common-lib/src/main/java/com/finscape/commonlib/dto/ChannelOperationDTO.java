package com.finscape.commonlib.dto;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class ChannelOperationDTO {

	private String serviceName;

	private String channelName;

	private String operationName;

	@JsonProperty("expirationDate")
	private Date expirationDate;

	private String version;

	private Integer active;

	private String channelId;

	private String ipWhitelistFlag;		
	
	private String rateLimitType;
	
	private Integer requestAPICount;
}
