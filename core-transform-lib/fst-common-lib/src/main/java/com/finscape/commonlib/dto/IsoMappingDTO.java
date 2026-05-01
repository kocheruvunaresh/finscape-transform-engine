package com.finscape.commonlib.dto;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
//@EntityListeners(AuditingEntityListener.class)
public class IsoMappingDTO {

	@Id
	@Column(name = "id")
	private String mappingID;

	@JsonProperty("port")
	private String port;

	@JsonProperty("hostName")
	private String hostName;

	@JsonProperty("channelName")
	private String channelName;

	@CreatedBy
	private String createdBy;

	@LastModifiedDate
	private Date updatedDate;

	@LastModifiedBy
	private String modifiedBy;

	@JsonProperty("service_id")
	private String serviceId;

	@JsonProperty("mappingID")
	public String getMappingID() {
		return mappingID;
	}

	@JsonProperty("mappingID")
	public void setMappingID(String mappingID) {
		this.mappingID = mappingID;
	}

	@JsonProperty("port")
	public String getPort() {
		return port;
	}

	@JsonProperty("port")
	public void setPort(String port) {
		this.port = port;
	}

	public String getHostName() {
		return hostName;
	}

	public void setHostName(String hostName) {
		this.hostName = hostName;
	}

	public String getChannelName() {
		return channelName;
	}

	public void setChannelName(String channelName) {
		this.channelName = channelName;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public Date getUpdatedDate() {
		return updatedDate;
	}

	public void setUpdatedDate(Date updatedDate) {
		this.updatedDate = updatedDate;
	}

	public String getModifiedBy() {
		return modifiedBy;
	}

	public void setModifiedBy(String modifiedBy) {
		this.modifiedBy = modifiedBy;
	}

	public String getServiceId() {
		return serviceId;
	}

	public void setServiceId(String serviceId) {
		this.serviceId = serviceId;
	}

}