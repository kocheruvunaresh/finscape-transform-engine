package com.finscape.commonlib.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class AuthRoleRequest extends BaseReq {
	/**
	* 
	*/
	private static final long serialVersionUID = 1L;

	@NotNull
	private Long roleId;

	@NotNull
	private Long versionNo;

	private String authorizedStatus;

	private String operation;

}
