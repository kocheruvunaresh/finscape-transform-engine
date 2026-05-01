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

import lombok.Data;

@Data
@Entity
@Table(name = "CONFIGURATOR_HISTORY_ROLE")
@IdClass(RoleIdVersionCmpKey.class)
public class UserRoleHistoryEntity implements Serializable {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "role_id")
	private long roleId;

	@Id
	@Column(name = "version_no")
	private long versionNo;

	private String activeStatus;

	private String roleName;

	private String roleDesc;

	@Column(name = "authorized_by")
	private Integer authorizedBy;

	@Column(name = "authorized_date")
	private Date authorizedDate;

	@Column(name = "authorized_status")
	private String authorizedStatus;

	private String remarks;

	@CreatedDate
	private Date createdDate;

	@CreatedBy
	private Integer createdBy;

	@LastModifiedDate
	private Date updatedDate;

	@LastModifiedBy
	private Integer modifiedBy;

	private String operation;

}
