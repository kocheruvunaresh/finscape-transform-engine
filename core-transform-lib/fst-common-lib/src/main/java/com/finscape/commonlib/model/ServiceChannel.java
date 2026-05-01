package com.finscape.commonlib.model;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@Table(name = "channel")
@EntityListeners(AuditingEntityListener.class)
@Data
@IdClass(ChannelIdVersionCmpKey.class)
public class ServiceChannel implements Serializable {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id")
	@JsonProperty("id")
	private String id;

	@Column(name = "channel_name")
	@JsonProperty("channelName")
	private String channelName;

	@JsonProperty("description")
	@Column(name = "description")
	private String description;

	@JsonProperty("apiType")
	@Column(name = "api_type")
	private String apiType;

	@JsonProperty("serviceType")
	@Column(name = "service_type")
	private String serviceType;

	@JsonProperty("adapterType")
	@Column(name = "adapter_type")
	private String adapterType;

	@Column(name = "client_id")
	private String clientId;

	@Column(name = "client_secret_raw")
	private String clientSecretRaw;

	@Column(name = "client_secret")
	private String clientSecret;

	@Column(name = "subscription_type")
	private String subscriptionType;

	private Date createdDate;

	private Integer createdBy;

	private Date updatedDate;

	private Integer modifiedBy;

	@Column(name = "ip_whitelist_flag")
	@JsonProperty("ipWhitelistFlag")
	private String ipWhitelistFlag;

	@Column(name = "version_no")
	private Integer versionNo;

	private Integer authorizedBy;

	private Date authorizedDate;

	@Column(name = "authorized_status")
	private String authorizedStatus;
	
	@Column(name = "operation")
	private String operation;
	
	@Column(name = "rate_limit_type")
	private String rateLimitType;
	
	@Column(name = "api_rate_limit")
	private Integer apiRateLimit;
	
	@JsonIgnore
	@OneToMany(mappedBy = "channel", cascade = CascadeType.ALL)
	private List<ChannelOperation> channelOperation;
	
}
