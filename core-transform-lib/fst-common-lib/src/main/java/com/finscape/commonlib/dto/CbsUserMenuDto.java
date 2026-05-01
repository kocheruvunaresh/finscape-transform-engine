package com.finscape.commonlib.dto;

import lombok.Data;

@Data

public class CbsUserMenuDto {

	private Long menuId;

	private Long parentMenuId;

	private String menuName;

	private Long displayOrder;

	private String userPermission;

	private String menuKey;

	public CbsUserMenuDto() {

	}

	public CbsUserMenuDto(Long menuId, Long parentMenuId, String menuName, Long displayOrder, String userPermission,
			String menuKey) {
		this.menuId = menuId;
		this.parentMenuId = parentMenuId;
		this.menuName = menuName;
		this.displayOrder = displayOrder;
		this.userPermission = userPermission;
		this.menuKey = menuKey;
	}

}
