package com.finscape.commonlib.dto;

import java.util.Date;

import lombok.Data;

@Data
public class IpWhitelistDTO {

	private int id;

	private String channelId;

	private String serviceId;

	private String operationId;

	private Integer basicAuthId;

	private String ipDetails;

	private Date createdDate;

	private Integer createdBy;

	private Date updatedDate;

	private Integer modifiedBy;

	private int versionNo;

	private Integer authorizedBy;

	private Date authorizedDate;

	private String authorizedStatus;

}
