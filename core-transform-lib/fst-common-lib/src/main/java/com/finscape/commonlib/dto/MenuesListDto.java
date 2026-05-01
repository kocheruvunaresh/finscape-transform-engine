package com.finscape.commonlib.dto;

import lombok.Data;

@Data
public class MenuesListDto {
	
	private long menuId;

	private String menuName;

	private String activeStatus;

	private String defaultPermission;
	
	private String menuKey;
	
	private long parentMenuId;

}
