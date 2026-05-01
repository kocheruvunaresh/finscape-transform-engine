
package com.finscape.commonlib.request;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class LoginUserRequest extends BaseReq {

	private static final long serialVersionUID = -872604043224193368L;

	private Integer id;

	private Integer userId;

	private String userName;

	private String email;

	private String mobileNo;

	private List<RoleAndId> roles = new ArrayList<>();

	private short enabled;

	private Integer versionNo;

	private String authorizedStatus;
	
	private String operation;
	


}
