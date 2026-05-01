package com.finscape.commonlib.model;

import java.io.Serializable;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Entity
@Table(name = "ip_whitelist_his")
@Data
@IdClass(IpIdVersionCmpKey.class)
public class IPWhitelistHistoryEntity implements Serializable {
	
	private static final long serialVersionUID = 1070624553861292049L;

	@Id
	@Column(name = "id")
	private int id;

	@Column(name = "channel_id")
	private String channelId;

	@Column(name = "service_id")
	private String serviceId;

	@Column(name = "operation_id")
	private String operationId;

	@Column(name = "basic_auth_id")
	@JsonProperty("basicAuthId")
	private Integer basicAuthId;

	@Column(name = "ip_details")
	private String ipDetails;

	@CreatedDate
	private Date createdDate;

	@CreatedBy
	private Integer createdBy;

	@LastModifiedDate
	private Date updatedDate;

	@LastModifiedBy
	private Integer modifiedBy;

	private Integer versionNo;

	private Integer authorizedBy;

	private Date authorizedDate;

	private String authorizedStatus;

	private String operation;

}
