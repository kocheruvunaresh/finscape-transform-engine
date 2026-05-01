package com.finscape.commonlib.dto;

import lombok.Data;

@Data
public class RoleListDto {

	private long roleId;

	private long versionNo;

	private String activeStatus;

	private String roleName;

	private String roleDesc;

}
