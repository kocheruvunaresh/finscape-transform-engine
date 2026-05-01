package com.finscape.commonlib.repository;

import java.util.List;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.dto.CbsUserMenuDto;
import com.finscape.commonlib.model.MenuesEntity;

@Repository
@Transactional
public interface MenuesRepository extends JpaRepository<MenuesEntity, Long> {

	@Query(name = "findMenu", nativeQuery = true)
	List<CbsUserMenuDto> findMenus(@Param("userId") long userId, @Param("versionNo") Integer versionNo,
			@Param("rversionNo") long rversionNo, @Param("roleId") long roleId);
	
	public MenuesEntity findByMenuIdAndActiveStatus(Long menuId, String activeStatus); 
	
	
	@Query(value = "select * from CBS_MENUS where active_status = 'Y'", nativeQuery = true)
	public List<MenuesEntity> getAllEnabledMenues();

}
