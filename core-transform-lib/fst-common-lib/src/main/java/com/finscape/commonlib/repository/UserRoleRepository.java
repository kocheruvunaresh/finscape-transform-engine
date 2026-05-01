
package com.finscape.commonlib.repository;

import java.util.List;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.finscape.commonlib.dto.UserListRoleDto;
import com.finscape.commonlib.model.UserRole;

@Repository
@Transactional
public interface UserRoleRepository extends JpaRepository<UserRole, Long>, JpaSpecificationExecutor<UserRole>{
	
	public UserRole findByRoleIdAndActiveStatus(long roleId,String activeStatus);
	
	public UserRole findByRoleIdAndAuthorizedStatus(long roleId,String authStatus);
	
	@Query(name = "findAllUserRole", nativeQuery = true)
	List<UserListRoleDto> findAllUserRoleList(@Param("userId") Integer userId,@Param("versionNo") Integer versionNo);
	
	@Query(value = "SELECT max(role_id) FROM CONFIGURATOR_ROLE", nativeQuery = true)
	public Long getNextId();
	
	public UserRole findByRoleNameIgnoreCase(String roleName);
	
	public List<UserRole> findByRoleId(Long roleId);
	
	public UserRole findByRoleIdAndVersionNo(Long roleId, Long versionNo);
	
	
	public void deleteByRoleIdAndVersionNoAndAuthorizedStatus(Long roleId, Long versionNo, String authorizedStatus);
 
	public UserRole findByRoleIdAndAuthorizedStatus(Long roleId, String authorizedStatus );
	
	public List<UserRole> findByAuthorizedStatus(String  authStatus);
	
	

}