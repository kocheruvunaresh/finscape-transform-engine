package com.finscape.commonlib.model;

import java.io.Serializable;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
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
@Table(name = "email_adapter_history")
@Data
public class EmailAdapterHistoryEntity implements Serializable{
	
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "email_his_sequence")
	@SequenceGenerator(name = "email_his_sequence", sequenceName = "EMAIL_HIS_SEQ", allocationSize = 1)
	@Column(name = "email_Seq_Id")
	private long emailSeqId;
	
	
	@Column(name = "id")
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

}
