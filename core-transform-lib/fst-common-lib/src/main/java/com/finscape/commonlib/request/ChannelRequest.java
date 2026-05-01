package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class ChannelRequest extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = -4467057324552888424L;

	private String id;

	private String channelName;

	private String description;

	private String apiType;

	private String serviceType;

	private String adapterType;

	private String clientId;

	private String clientSecretRaw;

	private String clientSecret;

	private String subscriptionType;

	private String ipWhitelistFlag;

	private String authorizedStatus;

	private int versionNo;

	private String operation;
	
	private String rateLimitType;
	
	private Integer apiRateLimit;
	

}
