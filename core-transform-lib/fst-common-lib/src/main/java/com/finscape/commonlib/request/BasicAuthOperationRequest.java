package com.finscape.commonlib.request;

import java.util.Date;

import lombok.Data;

@Data
public class BasicAuthOperationRequest {

	private String id;

	private String operationId;

	private String serviceId;

	private String serviceName;

	private String operationName;

	private Double version;

	private Date expirationDate;

	private Integer apiRateLimit;

	private Integer active = 0;

	private Integer status;

	private Date createdDate;

	private Integer createdBy;

	private Integer versionNo;

	private Date updatedDate;

	private Integer modifiedBy;

}
