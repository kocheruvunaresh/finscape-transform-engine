package com.finscape.commonlib.request;

import jakarta.validation.constraints.NotNull;

import lombok.Data;

@Data
public class RolePermissionList {
	
	private static final long serialVersionUID = 1L;

	@NotNull
	private Integer menuId;
	
	private String permission;

}
