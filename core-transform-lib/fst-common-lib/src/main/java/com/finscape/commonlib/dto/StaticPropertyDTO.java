package com.finscape.commonlib.dto;

import java.util.Date;

import lombok.Data;

@Data
public class StaticPropertyDTO {

	private int id;

	private String prptyName;

	private String prptyValue;

	private Date createdDate;

	private int createdBy;

	private Date updatedDate;

	private int modifiedBy;

	private int versionNo;

	private int authorizedBy;

	private Date authorizedDate;

	private String authorizedStatus;
}
