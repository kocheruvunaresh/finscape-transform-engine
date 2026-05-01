package com.finscape.commonlib.dto;

import lombok.Data;

@Data
public class ParentMenusListDto {
	
	private long menuId;

	private String menuName;
	
	private String menuKey;

	private String activeStatus;

	private String defaultPermission;
	
	private long parentMenuId;
	
	private long displayOrder;

}
