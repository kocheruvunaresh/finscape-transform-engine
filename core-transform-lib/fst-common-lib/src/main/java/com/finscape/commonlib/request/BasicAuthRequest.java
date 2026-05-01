package com.finscape.commonlib.request;

import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class BasicAuthRequest {

	private Long userId;

	private String username;

	private String password;

	private String emailId;

	private String mobileNo;

	private boolean disabled;

	private String rawPassword;

	private String description;

	private String ipWhitelistFlag;

	private String adminFlag;

	private int versionNo;

	private String authorizedStatus;

	@JsonProperty("id")
	private int id;

	private String requestId;

	private String operation;

	private List<BasicAuthOperationRequest> apiList = new ArrayList<>();
}
