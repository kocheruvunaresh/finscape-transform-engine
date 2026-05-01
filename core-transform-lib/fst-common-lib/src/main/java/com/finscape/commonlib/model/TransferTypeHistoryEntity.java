package com.finscape.commonlib.model;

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
@Data
@Table(name = "TRANSFER_TYPE_HIS")
@IdClass(TransferTypeIdVersionCmpKey.class)
public class TransferTypeHistoryEntity {

	@Id
	@Column(name = "payment_id")
	private int id;

	@Column(name = "transaction_type")
	private String transactionType;

	@Column(name = "transaction_type_desc")
	private String transactionTypeDesc;

	@Column(name = "uri")
	private String uri;

	@Column(name = "prefix")
	private String prefix;

	@Column(name = "uri2")
	private String uri2;

	@Column(name = "prefix2")
	private String prefix2;

	@Column(name = "prefix_flag_required")
	private String prefixFlagRequired;

	@Column(name = "prefix_value")
	private String prefixValue;

	@Column(name = "additional_fields")
	private String additionalFields;
	
	@JsonProperty("apiServiceId")
	@Column(name = "api_service_id")
	private String apiServiceId;

	@JsonProperty("apiOperationId")
	@Column(name = "api_operation_id")
	private String apiOperationId;
	
	@Column(name = "cdata_flag")
	private String cdataFlag;
	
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
    
    @Column(name = "active_status")
    private String activeStatus;
}