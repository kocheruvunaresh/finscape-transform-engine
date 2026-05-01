package com.finscape.commonlib.repository;

import java.util.List;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.RoleMenuMapEntity;

@Transactional
@Repository
public interface RoleMenuMapRepository extends JpaRepository<RoleMenuMapEntity, Long>{
	
	void deleteByRoleIdAndVersionNo(Long roleId, Long versionNo);
	
	List<RoleMenuMapEntity> findByRoleIdAndVersionNo(Long roleId, Long versionNo);

}
