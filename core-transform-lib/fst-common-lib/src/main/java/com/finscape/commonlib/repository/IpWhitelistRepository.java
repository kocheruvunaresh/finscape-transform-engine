package com.finscape.commonlib.repository;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.IPWhitelistEntity;

@Transactional
@Repository
public interface IpWhitelistRepository
		extends JpaRepository<IPWhitelistEntity, Long>, JpaSpecificationExecutor<IPWhitelistEntity> {

	@Cacheable(value = "IPWhitelistExistsByIp", key = "#p0", unless = "#p0==null or #p0.length()==0")
	@Query(value = "select id, ipAddress from ip_whitelist where ( CHANNEL_ID = :channelId or SERVICE_ID= :serviceId or OPERATION_ID = :operationId or BASIC_AUTH_ID=:basicAuthId)", nativeQuery = true)
	public List<Object> validateIPAddress(@Param("channelId") String channelId, @Param("serviceId") String serviceId,
			@Param("operationId") String operationId, @Param("basicAuthId") String basicAuthId);

	public List<IPWhitelistEntity> findById(int id);

	public void deleteById(int id);

	@Query(value = "SELECT max(id) FROM IP_WHITELIST", nativeQuery = true)
	public Integer getNextId();

	public IPWhitelistEntity findByIdAndVersionNo(int id, int versionNo);

	public IPWhitelistEntity findByIdAndAuthorizedStatus(int id, String authStatus);

	public void deleteByIdAndVersionNoAndAuthorizedStatus(int id, int versionNo, String authStatus);

	public void deleteByIdAndVersionNo(int id, int versionNo);

	@Query(value = "SELECT ip.id, ip.channelId, ip.serviceId, ip.operationId, ip.basicAuthId, ip.ipDetails, ip.createdDate, ip.createdBy,"
			+ " ip.updatedDate, ip.modifiedBy, ip.versionNo, ip.authorizedBy, ip.authorizedDate, ip.authorizedStatus,"
			+ " cu.userName AS createdByName, mu.userName AS modifiedByName, au.userName AS authorizedByName  "
			+ " FROM IPWhitelistEntity ip LEFT JOIN LoginUserEntity cu ON ip.createdBy = cu.id "
			+ " LEFT JOIN LoginUserEntity mu ON ip.modifiedBy = mu.id LEFT JOIN LoginUserEntity au ON ip.authorizedBy = au.id ORDER BY ip.id ASC")
	public List<Object[]> getAllIpWhiteListData();
	
	@Cacheable(value = "IPWhitelistDetails", key = " #root.methodName + #ipAddress", unless = "#ipAddress==null or #ipAddress.length()==0")
	@Query("SELECT c.id, c.channelId, c.serviceId, c.operationId, c.basicAuthId, c.ipDetails FROM IPWhitelistEntity c WHERE authorizedStatus='A' and c.ipDetails like %:ipAddress% ")
	public List<Object[]> fetchIPDetails(@Param("ipAddress") String ipAddress);

}
