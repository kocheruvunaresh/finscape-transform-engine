package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Entity
@Data
@EntityListeners(AuditingEntityListener.class)
public class IsoMapping {

	@Id
	@Column(name = "id")
	private String mappingID;

	@JsonProperty("isoPortNo")
	private String isoPortNo;

	@JsonProperty("isoHostName")
	private String isoHostName;

	@JsonProperty("isoChannelName")
	private String isoChannelName;

	@JsonProperty("isoOperationType")
	private String isoOperationType;

	@CreatedBy
	private String createdBy;

	@LastModifiedDate
	private Date updatedDate;

	@LastModifiedBy
	private String modifiedBy;

	@JsonProperty("service_id")
	private String serviceId;

	@JsonProperty("operation_id")
	private String operationId;
	
    @JsonProperty("sourceRequestFileData")
    private String sourceRequestFileData;
    
    @JsonProperty("destinationRequestFileData")
    private String destinationRequestFileData;
    
    @JsonProperty("sourceResponseFileData")
    private String sourceResponseFileData;
    
    @JsonProperty("destinationResponseFileData")
    private String destinationResponseFileData;
    
    @JsonProperty("reqMapping")
    private String reqMapping;
    
    @JsonProperty("resMapping")
    private String resMapping;
    

}