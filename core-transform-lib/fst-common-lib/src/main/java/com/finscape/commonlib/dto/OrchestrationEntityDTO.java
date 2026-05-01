package com.finscape.commonlib.dto;

import java.util.Date;

import lombok.Data;

/**
 * @author Naresh
 *
 */

@Data
public class OrchestrationEntityDTO {

	private long id;

	private String serviceId;

	private String operationId;

	private String orchServiceId;

	private String orchOperationId;

	private int apiSequence;

	private int retryCount;

	private String processLogicFilename;

	private String prePostSetlogic;

	private String operationMode;

	private Date createdDate;

	private String createdBy;

	private Date updatedDate;

	private String modifiedBy;
	
	private String name;
	
	private String apiDescription;
	
	private String apiName;
	
	private String serviceName;
	
	private String operationName;
	
}