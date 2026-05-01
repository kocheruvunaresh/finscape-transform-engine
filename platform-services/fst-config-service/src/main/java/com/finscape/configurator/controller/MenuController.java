package com.finscape.configurator.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.finscape.configurator.service.MenuService;
import com.finscape.commonlib.dto.MenuesListDto;
import com.finscape.commonlib.dto.ParentMenusListDto;
import com.finscape.commonlib.request.BaseReq;

@RestController
@RequestMapping("/menus")
@CrossOrigin
public class MenuController {
	
	static Logger logger = LoggerFactory.getLogger(MenuController.class);
	
	@Autowired
	MenuService menuService;
	
	@PostMapping("/getallmenues")
	public List<MenuesListDto> getAllMenues(@RequestBody BaseReq baseReq ) {
		logger.info("MenuController.getAllMenues started");
		return menuService.getAllMenuesList();
	}

	@PostMapping("/getparentmenus")
	public List<ParentMenusListDto> getParentMenus(@RequestBody BaseReq baseReq ) {
		logger.info("MenuController.getAllMenues started");
		return menuService.getParentMenus();
	}
	
	
	
	

}
