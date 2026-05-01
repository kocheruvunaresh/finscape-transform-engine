package com.finscape.commonlib.request;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class CreateRoleRequest extends BaseReq {

	private static final long serialVersionUID = 1L;

	@NotNull
	@NotBlank
	@NotEmpty
	private String roleName;

	@NotNull
	@NotBlank
	@NotEmpty
	private String roleDesc;

	private List<RolePermissionList> rolePermissionList = new ArrayList<>();

}
