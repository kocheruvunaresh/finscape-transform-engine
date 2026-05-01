package com.finscape.commonlib.request;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
public class SwiftAdapterRequest extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private String id;
	
	private String apiName;
	
	private String apiDescription;
	
	private String appOperationName;
	
	private String cronExpression;

	// Source
	private String serviceId;

	private String operationId;

	private Double version;

	private String sourcePath;

	private String sourceBackupPath;

	private String sourceType;

	private String sourcePattern;

	private String destinationPath;

	private String destinationType;

	private String destinationPattern;

	private boolean enabled;

	private String staticValues;

	private String errorFilesPath;
	
	private String createdBy;

}
