package com.finscape.commonlib.dto;

import lombok.Data;

@Data
public class UserListRoleDto {

	private Long roleId;

	private String roleName;

	public UserListRoleDto(Long roleId, String roleName) {
		this.roleId = roleId;
		this.roleName = roleName;
	}

	public UserListRoleDto() {
	}
	
	
	

}
