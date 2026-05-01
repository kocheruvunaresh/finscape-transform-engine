package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class UserRoleRequest extends BaseReq {

	private static final long serialVersionUID = 1L;

	private Integer versionNo;

}
