package com.finscape.commonlib.model;

import java.io.Serializable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Data;

@Data
@Entity
@Table(name = "CBS_APIMGR_USER_ROLE_MAP_HIS")
public class UserRoleMapHistoryEntity implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	private long userRoleId;

	private long roleId;

	@Column(name = "user_id")
	private Integer userId;

	@Column(name = "user_version_no")
	private Integer userVersionNo;

}
