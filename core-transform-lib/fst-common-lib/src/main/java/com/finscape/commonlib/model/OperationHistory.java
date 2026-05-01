package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "operation_history")
public class OperationHistory {


	@Id
	@GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "operation_his_sequence")
	@SequenceGenerator(name = "operation_his_sequence", sequenceName = "OPERATION_HIS_SEQ", allocationSize = 1)
	@Column(name = "id")
	private long id;
	
	@Column(name = "operationid")
	@JsonProperty("operationId")
	private String operationId;

	@JsonProperty("apiName")
	private String apiName;

	@JsonProperty("query")
	private String query;

	@JsonProperty("apiDescription")
	private String apiDescription;

	@JsonProperty("name")
	private String name;

	@JsonProperty("soapAction")
	private String soapAction;

	@JsonProperty("appOperationName")
	private String appOperationName;

	@JsonProperty("servicedefinition_serviceid")
	private String servicedefinition_serviceid;
	
	@JsonProperty("requestClass")
	private String requestClass;

	@JsonProperty("responseClass")
	private String responseClass;
	
    @JsonProperty("sourceRequestFileName")
    private String sourceRequestFileName;
    
    @JsonProperty("destinationRequestFileName")
    private String destinationRequestFileName;
    
    @JsonProperty("sourceResponseFileName")
    private String sourceResponseFileName;
    
    @JsonProperty("destinationResponseFileName")
    private String destinationResponseFileName;
    
    @JsonProperty("manualMapping")
	private Boolean manualMapping;
    
    @CreatedDate
    private Date createdDate;
    
    @CreatedBy
    private String createdBy;
    
    @LastModifiedDate
    private Date updatedDate;

    @LastModifiedBy
    private String modifiedBy;
    
    @JsonProperty("prePostSetdata")
    @Column(length = 1000)
    private String prePostSetdata;

	private String inputFormatType;
    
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
