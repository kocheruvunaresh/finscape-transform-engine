package com.finscape.commonlib.repository;

import java.util.List;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.UserRoleMapEntity;

@Repository
@Transactional
public interface UserRoleMapRepository extends JpaRepository<UserRoleMapEntity, Long> {
	
	UserRoleMapEntity findByRoleIdAndUserIdAndUserVersionNo(long roleid, Integer userId,Integer versionNo);
	
	List<UserRoleMapEntity> findByUserIdAndUserVersionNo(Integer userId,Integer versionNo);
	
	public void deleteByUserIdAndUserVersionNo(Integer userId,Integer versionNo);
	
	
	Long countByRoleId(Long roleId);

}
