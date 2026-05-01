package com.finscape.configurator.service;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finscape.commonlib.dto.MenuesListDto;
import com.finscape.commonlib.dto.ParentMenusListDto;
import com.finscape.commonlib.model.MenuesEntity;
import com.finscape.commonlib.repository.MenuesRepository;
import com.finscape.commonlib.repository.RoleRepository;

@Service
public class MenuService {
	
	static Logger logger = LoggerFactory.getLogger(MenuService.class);
	
	@Autowired
	MenuesRepository menuesRepository;
	
	@Autowired
	RoleRepository roleRepository;
	
	public List<MenuesListDto> getAllMenuesList() {
		logger.info("MenuService.getAllMenuesList.Start");
		List<MenuesListDto> menuesList = new ArrayList<>();
		for(MenuesEntity menuesEntity : menuesRepository.getAllEnabledMenues()) {
			MenuesListDto menuesListDto = new MenuesListDto();
			menuesListDto.setMenuId(menuesEntity.getMenuId());
			menuesListDto.setMenuName(menuesEntity.getMenuName());
			menuesListDto.setActiveStatus(menuesEntity.getActiveStatus());
			menuesListDto.setDefaultPermission(menuesEntity.getDefaultPermission());
			menuesListDto.setMenuKey(menuesEntity.getMenuKey());
			menuesListDto.setParentMenuId(menuesEntity.getParentMenuId());
			menuesList.add(menuesListDto);
		}
		logger.info("MenuService.getAllMenuesList.end");
		return menuesList;
		
	}
	
	
	public List<ParentMenusListDto> getParentMenus() {
		logger.info("MenuService.getAllMenuesList.Start");
		List<ParentMenusListDto> menuesList = new ArrayList<>();
		
		for(MenuesEntity menuesEntity : menuesRepository.findAll()) {
		//for(MenuesEntity menuesEntity : menuesRepository.findByParentmenuid(0)) {
			ParentMenusListDto menuesListDto = new ParentMenusListDto();
			menuesListDto.setMenuId(menuesEntity.getMenuId());
			menuesListDto.setMenuName(menuesEntity.getMenuName());
			menuesListDto.setActiveStatus(menuesEntity.getActiveStatus());
			menuesListDto.setDefaultPermission(menuesEntity.getDefaultPermission());
			menuesListDto.setMenuKey(menuesEntity.getMenuKey());
			menuesListDto.setParentMenuId(menuesEntity.getParentMenuId());
			menuesListDto.setDisplayOrder(menuesEntity.getDisplayOrder());
			menuesList.add(menuesListDto);
		}
		logger.info("MenuService.getAllMenuesList.end");
		return menuesList;
		
	}

}
