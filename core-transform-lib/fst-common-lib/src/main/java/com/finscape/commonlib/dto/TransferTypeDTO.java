package com.finscape.commonlib.dto;

import java.util.Date;

import com.finscape.commonlib.model.ServiceType;

import lombok.Data;

@Data
public class TransferTypeDTO {

	private int id;

	private String transactionType;

	private String transactionTypeDesc;

	private String uri;

	private String prefix;

	private String uri2;

	private String prefix2;

	private String url;

	private String prefixFlagRequired;

	private String prefixValue;

	private String additionalFields;
	
	private String apiServiceId;

	private String apiOperationId;
	
	private String serviceName;

	private String operationName;

	private double versionNo;

	private ServiceType serviceType;

	private String cdataFlag;

	private int createdBy;

	private Date updatedDate;

	private int modifiedBy;

	private int authorizedBy;

	private Date authorizedDate;

	private String authorizedStatus;
	
	private String activeStatus;

}
