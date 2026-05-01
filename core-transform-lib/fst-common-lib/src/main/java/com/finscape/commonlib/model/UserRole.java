
package com.finscape.commonlib.model;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.ColumnResult;
import jakarta.persistence.ConstructorResult;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.NamedNativeQueries;
import jakarta.persistence.NamedNativeQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.SqlResultSetMapping;
import jakarta.persistence.SqlResultSetMappings;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.finscape.commonlib.dto.UserListRoleDto;


import lombok.Getter;
import lombok.Setter;

@SqlResultSetMappings({ @SqlResultSetMapping(name = "findRoles", classes = {
		@ConstructorResult(targetClass = UserListRoleDto.class, columns = {
				@ColumnResult(name = "roleId", type = Long.class), @ColumnResult(name = "roleName", type = String.class)

		}) }) })

@NamedNativeQueries(value = {

		@NamedNativeQuery(name = "findAllUserRole", query = ""
				+ "select distinct cr.role_id as roleId,cr.role_name as roleName from cbs_apimgr_user_role_map ur, configurator_role cr where ur.user_id = :userId and ur.user_version_no = :versionNo and ur.role_id = cr.role_id", resultSetMapping = "findRoles") })

@Getter
@Setter
@Entity
@Table(name = "configurator_role")
@IdClass(RoleIdVersionCmpKey.class)
public class UserRole implements Serializable {
	private static final long serialVersionUID = -872604043224193368L;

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
	
	@JsonIgnore
	@OneToMany(mappedBy = "role", cascade = CascadeType.ALL)
	private List<RoleMenuMapEntity> permissions;
	
	private String operation;
	
	
}
