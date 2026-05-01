package com.finscape.commonlib.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.util.Date;

import jakarta.persistence.*;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "database_adapter")
public class DatabaseDetails {

	@Id
	@Column(name = "id")
    private String id;

    @JsonProperty("service_id")
    private String serviceId;

    @JsonProperty("dbUrl")
    private String databaseUrl;

    @JsonProperty("dbUserName")
    private String databaseUserName;

    @JsonProperty("dbPassword")
    private String dbPassword;

    @JsonProperty("dbDriverName")
    private String databaseDriverName;

    @JsonProperty("dbType")
    private String databaseType;

    @CreatedBy
    private String createdBy;
    
    @LastModifiedDate
    private Date updatedDate;

    @LastModifiedBy
    private String modifiedBy;

	@JsonProperty("id")
	public String getId() {
		return id;
	}

	@JsonProperty("id")
	public void setId(String id) {
		this.id = id;
	}

	@JsonProperty("serviceId")
	public String getServiceId() {
		return serviceId;
	}

	@JsonProperty("serviceId")
	public void setServiceId(String serviceId) {
		this.serviceId = serviceId;
	}

	@JsonProperty("dbUrl")
	public String getDatabaseUrl() {
		return databaseUrl;
	}

	@JsonProperty("dbUrl")
	public void setDatabaseUrl(String databaseUrl) {
		this.databaseUrl = databaseUrl;
	}

	@JsonProperty("databaseUserName")
	public String getDatabaseUserName() {
		return databaseUserName;
	}

	@JsonProperty("databaseUserName")
	public void setDatabaseUserName(String databaseUserName) {
		this.databaseUserName = databaseUserName;
	}

	@JsonProperty("dbPassword")
	public String getDbPassword() {
		return dbPassword;
	}

	@JsonProperty("dbPassword")
	public void setDbPassword(String dbPassword) {
		this.dbPassword = dbPassword;
	}

	@JsonProperty("dbDriverName")
	public String getDatabaseDriverName() {
		return databaseDriverName;
	}

	@JsonProperty("dbDriverName")
	public void setDatabaseDriverName(String string) {
		this.databaseDriverName = string;
	}

	@JsonProperty("dbType")
	public String getDatabaseType() {
		return databaseType;
	}

	@JsonProperty("dbType")
	public void setDatabaseType(String databaseType) {
		this.databaseType = databaseType;
	}

	@JsonProperty("createdBy")
	public String getCreatedBy() {
		return createdBy;
	}

	@JsonProperty("createdBy")
	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	@JsonProperty("updatedDate")
	public Date getUpdatedDate() {
		return updatedDate;
	}

	@JsonProperty("updatedDate")
	public void setUpdatedDate(Date updatedDate) {
		this.updatedDate = updatedDate;
	}

	@JsonProperty("modifiedBy")
	public String getModifiedBy() {
		return modifiedBy;
	}

	@JsonProperty("modifiedBy")
	public void setModifiedBy(String modifiedBy) {
		this.modifiedBy = modifiedBy;
	}

    

    
}