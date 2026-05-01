package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@Table(name = "channel_operation_his")
@EntityListeners(AuditingEntityListener.class)
@Data
public class ChannelOperationHistory {

	@Id
	@Column(name = "id")
	@JsonProperty("id")
	private String id;

	@Column(name = "api_name")
	@JsonProperty("apiName")
	private String apiName;

	@Column(name = "api_key")
	@JsonProperty("apiKey")
	private String apiKey;

	@Column(name = "operation_id")
	@JsonProperty("operationId")
	private String operationId;

	@Column(name = "operation_name")
	@JsonProperty("operationName")
	private String operationName;

	@Column(name = "expiration_date")
	@JsonProperty("expirationDate")
	private Date expirationDate;

	@Column(name = "api_rate_limit")
	@JsonProperty("apiRateLimit")
	private Integer apiRateLimit;

	@Column(name = "service_id")
	@JsonProperty("serviceId")
	private String serviceId;

	@Column(name = "service_name")
	@JsonProperty("serviceName")
	private String serviceName;

	@Column(name = "app_operation_name")
	@JsonProperty("appOperationName")
	private String appOperationName;

	@Column(name = "version")
	@JsonProperty("version")
	private Double version;

	@Column(name = "active")
	@JsonProperty("active")
	private Integer active = 0;

	@JsonProperty("status")
	@Column(name = "status", columnDefinition = "int default 0")
	private Integer status;

	private Date createdDate;

	private Integer createdBy;

	@Column(name = "version_no")
	private Integer versionNo;

	@Transient
	private String displayAPIName;

	private Date updatedDate;

	private Integer modifiedBy;

	@Transient
	private Integer userId;

	@Column(name = "channel_id")
	private String channelId;

}
