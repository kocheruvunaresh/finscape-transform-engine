
package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class ChangePasswordRequest extends BaseReq{

	private String userName;

	private String oldPassword;

	private String password;

}
