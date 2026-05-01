package com.finscape.commonlib.dto;

import java.util.Date;
import lombok.Data;

@Data
public class UserRoleListDto {

	private long roleId;

	private long versionNo;

	private String activeStatus;

	private String roleName;

	private String roleDesc;

	private Integer authorizedBy;

	private Date authorizedDate;

	private String authorizedStatus;

	private String remarks;

	private Date createdDate;

	private Integer createdBy;

	private Date updatedDate;

	private Integer modifiedBy;

	private String operation;

}
