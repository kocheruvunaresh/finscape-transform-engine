package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import com.fasterxml.jackson.annotation.JsonBackReference;

import lombok.Data;


@Entity
@Table(name = "basicauth_operation")
@Data
public class BasicAuthOperation {

	@Id
	@Column(name = "id")
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "basicauth_operation_seqid")
	@SequenceGenerator(name = "basicauth_operation_seqid", sequenceName = "seq_basicauth_operation", allocationSize = 1)
	private Integer id;

	@ManyToOne(fetch = FetchType.EAGER)
    @JsonBackReference
	@JoinColumns({ @JoinColumn(name = "basicauth_userid", referencedColumnName = "user_id"), @JoinColumn(name = "version_no", referencedColumnName = "version_no") })
	private BasicAuthUsersEntity basicAuthUserId;

	@Column(name = "operation_id")
	private String operationId;

	@Column(name = "service_id")
	private String serviceId;

	@Column(name = "service_name")
	private String serviceName;

	@Column(name = "operation_name")
	private String operationName;

	@Column(name = "version")
	private Double version;

	@Column(name = "expiration_date")
	private Date expirationDate;

	@Column(name = "api_rate_limit")
	private Integer apiRateLimit;

	@Column(name = "active")
	private Integer active = 0;

	@Column(name = "status", columnDefinition = "int default 0")
	private Integer status;

	@Column(name = "created_date")
	private Date createdDate;

	@Column(name = "created_by")
	private Integer createdBy;

	@Column(name = "version_no", insertable = false, updatable = false)
	private Integer versionNo;

	@Column(name = "updated_date")
	private Date updatedDate;

	@Column(name = "modified_by")
	private Integer modifiedBy; 
	
}
