package com.finscape.commonlib.repository;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.BasicAuthUsersEntity;

@Transactional
@Repository
public interface BasicAuthUsersRepository
		extends JpaRepository<BasicAuthUsersEntity, Long>, JpaSpecificationExecutor<BasicAuthUsersEntity> {

	BasicAuthUsersEntity findByUsername(@Param("username") String username);

	BasicAuthUsersEntity findByUsernameAndAuthorizedStatus(String username, String authorizedStatus);

	List<BasicAuthUsersEntity> findByUserId(long userId);

	@Query(value = "SELECT max(user_id) FROM basicauth_users", nativeQuery = true)
	Integer getNextId();

	BasicAuthUsersEntity findByUserIdAndVersionNo(int id, int versionNo);

	void deleteByUserIdAndVersionNoAndAuthorizedStatus(long userId, int versionNo, String rejectStatus);

	BasicAuthUsersEntity findByUserIdAndAuthorizedStatus(Long userId, String authStatus);

	BasicAuthUsersEntity findByUserIdAndVersionNo(Long userId, int versionNo);

	void deleteByUserIdAndVersionNo(Long userId, int versionNo);

	@Query(value = "SELECT bau.userId, bau.username, bau.pwd, bau.disabled, bau.accountExpired, bau.accountLocked, bau.credentialsExpired, "
			+ " bau.rawPassword, bau.userdtls, bau.ipWhitelistFlag, bau.createdDate, bau.createdBy, bau.updatedDate, bau.modifiedBy, bau.versionNo,"
			+ " bau.authorizedBy, bau.authorizedDate, bau.authorizedStatus, "
			+ " cu.userName AS createdByName, mu.userName AS modifiedByName, "
			+ " au.userName AS authorizedByName, bau.emailId, bau.mobileNo "
			+ " FROM BasicAuthUsersEntity bau "
			+ " LEFT JOIN LoginUserEntity cu ON bau.createdBy = cu.id "
			+ " LEFT JOIN LoginUserEntity mu ON bau.modifiedBy = mu.id "
			+ " LEFT JOIN LoginUserEntity au ON bau.authorizedBy = au.id ORDER BY bau.userId ASC")
	List<Object[]> getAllBasicAuthData();

	public static final String GET_BASICAUTH_DETAILS = "SELECT userId, username from BasicAuthUsersEntity ba "
			+ " WHERE ba.username = :username and ba.rawPassword= :rawPassword and ba.authorizedStatus='A' ";

	@Cacheable(value = "BasicAuthCredentials", key = " #root.methodName + #username + #rawPassword", unless = "#username==null or #username.length()==0 or #rawPassword==null or #rawPassword.length()==0")
	@Query(value = GET_BASICAUTH_DETAILS)
	public List<Object[]> findByUsernameAndRawPassword(@Param("username") String username, @Param("rawPassword") String rawPassword);

    @Query(value = "SELECT DISTINCT u FROM BasicAuthUsersEntity u LEFT JOIN FETCH u.apiList", countQuery = "SELECT COUNT(u) FROM BasicAuthUsersEntity u")
    Page<BasicAuthUsersEntity> findAllWithApiList(Pageable pageable);
}
