package com.finscape.commonlib.dto;

import lombok.Data;

@Data
public class UserRoleDto {

	private long roleId;

	private long userId;

	private Integer userVersionNo;
	
	private String roleName;

}
