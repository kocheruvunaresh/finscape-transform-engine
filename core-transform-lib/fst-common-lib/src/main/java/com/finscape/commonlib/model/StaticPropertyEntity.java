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

import lombok.Data;

@Entity
@Data
@Table(name = "static_prpty")
@IdClass(StaticIdVersionCmpKey.class)
public class StaticPropertyEntity {

	@Id
	@Column(name = "id")
	private int id;

	@Column(name = "prpty_name")
	private String prptyName;

	@Column(name = "prpty_value")
	private String prptyValue;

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

	@Column(name = "authorized_status")
	private String authorizedStatus;
	
	private String operation;

}