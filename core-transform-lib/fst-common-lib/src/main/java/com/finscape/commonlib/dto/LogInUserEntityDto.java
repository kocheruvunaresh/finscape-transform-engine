package com.finscape.commonlib.dto;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import lombok.Data;

@Data
public class LogInUserEntityDto {

	private Integer id;

	private String userName;

	private String password;

	private String email;

	private String mobileNo;

	private short enabled;

	private Date createdDate;

	private Integer createdBy;

	private Date updatedDate;

	private Integer modifiedBy;

	private Date currentLoginTime;

	private Date lastLoginTime;

	private Integer versionNo;

	private Integer authorizedBy;

	private Date authorizedDate;

	private String authorizedStatus;

	private String operation;

	//private List<RoleAndId> roles = new ArrayList<>();
	
	private List<UserListRoleDto> roles = new ArrayList<>();
	
	
}
