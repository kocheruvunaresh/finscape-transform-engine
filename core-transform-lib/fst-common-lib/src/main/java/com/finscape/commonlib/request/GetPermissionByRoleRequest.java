package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class GetPermissionByRoleRequest extends BaseReq{

	private static final long serialVersionUID = 1L;

	private long roleId;
	
	private long versionNo;
	
}
