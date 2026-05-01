package com.finscape.commonlib.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class IpWhitelistRequest extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = -5390815910297321029L;

	@JsonProperty("id")
	private int id;

	@JsonProperty("channelId")
	private String channelId;

	@JsonProperty("serviceId")
	private String serviceId;

	@JsonProperty("operationId")
	private String operationId;

	@JsonProperty("basicAuthId")
	private int basicAuthId;

	@JsonProperty("ipDetails")
	private String ipDetails;

	private int versionNo;

	private String authorizedStatus;

	private String operation;

}
