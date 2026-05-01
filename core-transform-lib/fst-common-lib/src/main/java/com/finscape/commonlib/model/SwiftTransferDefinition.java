package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;

//@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "swift_transfer_definition")
@Data
public class SwiftTransferDefinition {
	
	@Id
	private Integer id;

	private String cronExpression;

	// Source
	private String serviceId;

	private String operationId;
	
    //private Double    version;

	private String sourcePath;

	private String sourceBackupPath;

	@Enumerated(EnumType.STRING)
	private SwiftType sourceType;

	private String sourcePattern;

	// Destination
	//private String destinationServiceId;

	//private String destinationOperationId;

	//private Double destinationVersion;

	@Column(columnDefinition = "TEXT")
	private String destinationPath;

	@Enumerated(EnumType.STRING)
	private SwiftType destinationType;

	private String destinationPattern;

	@Column(name = "enabled")
	private boolean enabled;

	@Column(name = "static_values")
	private String staticValues;

	private String errorFilesPath;

	@CreatedDate
	@Temporal(TemporalType.TIMESTAMP)
	private Date createdDate;

	@CreatedBy
	private String createdBy;

	@LastModifiedDate
	@Temporal(TemporalType.TIMESTAMP)
	private Date lastModifiedDate;

	@LastModifiedBy
	private String lastModifiedBy;

}
