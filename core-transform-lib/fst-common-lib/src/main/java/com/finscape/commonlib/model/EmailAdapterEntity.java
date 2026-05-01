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

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@Data
@EntityListeners(AuditingEntityListener.class)
@Table(name = "email_adapter")
public class EmailAdapterEntity {

	@Id
	@Column(name = "id")
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "seq_email_adapter_id")
	@SequenceGenerator(name = "seq_email_adapter_id", sequenceName = "seq_email_adapter", allocationSize = 1)
	private long id;

	@JsonProperty("serviceId")
	private String serviceId;

	@JsonProperty("operationId")
	private String operationId;

	@JsonProperty("operationMode")
	private String operationMode;

	@JsonProperty("notificationType")
	private String notificationType;
	
	@JsonProperty("hostName")
	private String hostName;

	@JsonProperty("protocol")
	private String protocol;

	@JsonProperty("emailUsername")
	private String emailUsername;

	@JsonProperty("emailPassword")
	private String emailPassword;

	@JsonProperty("port")
	private String port;

	@JsonProperty("senderId")
	private String senderId;

	@JsonProperty("emailSubject")
	private String emailSubject;

	@JsonProperty("emailSmsBodyFilename")
	private String emailSmsBodyFilename;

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

}