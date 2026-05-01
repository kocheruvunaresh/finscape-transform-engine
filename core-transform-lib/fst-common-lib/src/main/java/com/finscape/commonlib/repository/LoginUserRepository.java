
package com.finscape.commonlib.repository;

import java.util.Date;
import java.util.List;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.LoginUserEntity;

@Repository
@Transactional
public interface LoginUserRepository
		extends JpaRepository<LoginUserEntity, String>, JpaSpecificationExecutor<LoginUserEntity> {

	public LoginUserEntity findByUserNameAndEnabled(String userName, short enabled);

	public LoginUserEntity findByUserNameAndEnabledAndAuthorizedStatus(String userName, short enabled,
			String authSTatus);

	public LoginUserEntity findByUserNameAndEmailAndEnabled(String userName, String email, short enabled);

	public List<LoginUserEntity> findByEmail(String email);

	public List<LoginUserEntity> findAll();

	public LoginUserEntity findById(Integer id);

	public void deleteById(Integer id);

	@Query(value = "select ui from LoginUserEntity ui where id = :id")
	public List<LoginUserEntity> fetchListById(@Param("id") Integer id);

	public LoginUserEntity findByIdAndVersionNo(Integer id, int versionNo);

	public LoginUserEntity findByUserNameAndVersionNo(String userName, int versionNo);

	public LoginUserEntity findByIdAndAuthorizedStatus(Integer id, String authorizedStatus);

	public void deleteByIdAndVersionNoAndAuthorizedStatus(Integer id, int versionNo, String authStatus);

	@Query(value = "SELECT max(id) FROM CONFIGURATOR_USERS", nativeQuery = true)
	Integer getNextId();

	public Long countByUserNameIgnoreCase(String userName);

	public LoginUserEntity findByUserName(String userName);

	public void deleteByIdAndVersionNo(Integer id, int versionNo);

	@Query(value = "SELECT COUNT(id) FROM LoginUserEntity where id =:id")
	public int getIdCount(Integer id);

	public int countByUserName(String userName);

	public LoginUserEntity findByUserNameAndAuthorizedStatus(String userName, String authStatus);

	public int countByUserNameAndAuthorizedStatus(String userName, String authStatus);

	@Query(value = "select userName  from LoginUserEntity lue where id =:id")
	public String getUserNameDeatils(Integer id);

	@Query(value = "SELECT u.id, u.userName, u.email, u.mobileNo,  u.enabled, u.createdDate, u.createdBy, u.updatedDate, u.modifiedBy, "
			+ " u.currentLoginTime, u.lastLoginTime, u.versionNo, u.authorizedBy, u.authorizedDate, u.authorizedStatus, "
			+ " cu.userName AS createdByName, mu.userName AS modifiedByName, au.userName AS authorizedByName FROM LoginUserEntity u	"
			+ " LEFT JOIN LoginUserEntity cu ON u.createdBy = cu.id LEFT JOIN LoginUserEntity mu ON u.modifiedBy = mu.id "
			+ " LEFT JOIN LoginUserEntity au ON u.authorizedBy = au.id  ORDER BY u.id ASC")
	public List<Object[]> getAllData();

	@Transactional
	@Modifying
	@Query(value = "update LoginUserEntity c set c.currentLoginTime = :currentLoginTime, c.lastLoginTime = :lastLoginTime, c.failedLoginCount=0 where c.id= :userId")
	public void updateTime(@Param("currentLoginTime") Date currentLoginTime, @Param("lastLoginTime") Date lastLoginTime, @Param("userId") Integer userId);

	@Transactional
	@Modifying
	@Query(value = "update LoginUserEntity c set c.blockedStatus = :blockedStatus, c.enabled= :enabled , c.failedLoginCount= :failedLoginCount where c.id= :userId and c.versionNo= :versionNo ")
	public void updateFailedLoginStatus(@Param("userId") Integer userId,@Param("versionNo") Integer versionNo, @Param("blockedStatus") String blockedStatus, 
			@Param("failedLoginCount") Integer failedLoginCount, @Param("enabled") short enabled);

}