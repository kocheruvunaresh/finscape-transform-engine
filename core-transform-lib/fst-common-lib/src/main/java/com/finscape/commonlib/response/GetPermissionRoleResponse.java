package com.finscape.commonlib.response;

import java.util.ArrayList;
import java.util.List;

import com.finscape.commonlib.request.PermissionList;


import lombok.Data;

@Data
public class GetPermissionRoleResponse {
	

	private String roleName;

	private long roleId;
	
	private long versionNo;

	private String roleDesc;

	private List<PermissionList> rolePermissionList = new ArrayList<>();


	

}

