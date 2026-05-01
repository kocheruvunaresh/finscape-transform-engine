package com.finscape.commonlib.model;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Data;

@Data
@Entity
@Table(name = "ROLE_MENU_MAP_HISTORY")
public class RoleMenuMapHistoryEntity implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "role_menu_id")
	private long roleMenuId;

	private long menuId;

	private String opPermission;

	@Column(name = "role_id")
	private long roleId;

	@Column(name = "version_no")
	private long versionNo;

}


