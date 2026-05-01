
package com.finscape.commonlib.dto;

import lombok.Data;

@Data
public class LoginUserDTO {
	private Integer id;

	private String userName;

	private String email;

	private String mobileNo;

	private String role;

	private short enabled;

}
