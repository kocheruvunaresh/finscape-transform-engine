package com.finscape.commonlib.dto;

import java.util.ArrayList;
import java.util.List;
import com.finscape.commonlib.model.BasicAuthOperation;

import lombok.Data;

@Data
public class BasicAuthDTO {

	private long userId;

	private String username;

	private String password;

	private boolean disabled;

	private String emailId;

	private String mobileNo;

	private boolean accountExpired;

	private boolean accountLocked;

	private boolean credentialsExpired;

	private String rawPassword;

	private String userdtls;

	private String ipWhitelistFlag;

	private String adminFlag;

	private Integer createdBy;

	private Integer modifiedBy;

	private Integer versionNo;

	private Integer authorizedBy;

	private String authorizedStatus;

	private String operation;

	private List<BasicAuthOperation> apiList = new ArrayList<>();

}
