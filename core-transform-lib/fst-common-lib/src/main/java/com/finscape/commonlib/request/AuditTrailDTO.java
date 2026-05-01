package com.finscape.commonlib.request;

import java.util.Date;

import lombok.Data;

@Data
public class AuditTrailDTO {

	private long auditTrailId;
	
	private String serviceName;
	
	private String operationName;
	
	private String url;
	
	private String status;
	
	private String statusDescription;
	
	private String userId;
	
	private String sourceRequest;
	
	private Date sourceRequestDate;
	
	private String sourceResponse;
	
	private Date sourceResponseDate;
	
	private Long serviceTime;
	
	private String destinationRequest;
	
	private String destinationResponse;
	
	private Date destinationResponseDate;
	
	private Date destinationRequestDate;
	
	private String channelName;

	private String drUrlEnabledStatus;

	private String apiId;
	
	private String  ipAddress;
}
