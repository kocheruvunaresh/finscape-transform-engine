package com.finscape.commonlib.model;

import java.io.Serializable;
import java.util.Date;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@Data
@Table(name = "orchestration_dtls_history")
public class OrchestrationHistoryEntity implements Serializable {

	private static final long serialVersionUID = 1L;
	
	@Id
	@Column(name = "id")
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

}
