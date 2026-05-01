package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

/**
 * @author Naresh
 *
 */

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@Data
@EntityListeners(AuditingEntityListener.class)
@Table(name = "orchestration_dtls")
public class OrchestrationEntity {

	@Id
	@Column(name = "id")
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "orche_id_sequence")
	@SequenceGenerator(name = "orche_id_sequence", sequenceName = "SEQ_ORCHESTRATION_DTLS", allocationSize = 1)
	private long id;

	@JsonProperty("serviceId")
	private String serviceId;

	@JsonProperty("operationId")
	private String operationId;

	@JsonProperty("orchServiceId")
	private String orchServiceId;

	@JsonProperty("orchOperationId")
	private String orchOperationId;

	@JsonProperty("apiSequence")
	private int apiSequence;

	@JsonProperty("retryCount")
	private int retryCount;

	@JsonProperty("processLogicFilename")
	private String processLogicFilename;

	@JsonProperty("prePostSetlogic")
	private String prePostSetlogic;

	@JsonProperty("operationMode")
	private String operationMode;

	@CreatedDate
	@Temporal(TemporalType.TIMESTAMP)
	private Date createdDate;

	@CreatedBy
	private String createdBy;

	@LastModifiedDate
	@Temporal(TemporalType.TIMESTAMP)
	private Date updatedDate;

	@LastModifiedBy
	private String modifiedBy;
	
	@Transient
	@JsonProperty("name")
	private String name;
	
	@Transient
	@JsonProperty("apiDescription")
	private String apiDescription;
	
	@Transient
	@JsonProperty("apiName")
	private String apiName;
	
	@Transient
	@JsonProperty("serviceName")
	private String serviceName;
	
	@Transient
	@JsonProperty("operationName")
	private String operationName;
	
	@Transient
	@JsonProperty("userId")
	private String userId;
	
	@Transient
	@JsonProperty("requestId")
	private String requestId;
	
}