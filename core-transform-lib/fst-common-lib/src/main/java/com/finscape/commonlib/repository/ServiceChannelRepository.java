package com.finscape.commonlib.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.ServiceChannel;

@Transactional
@Repository
public interface ServiceChannelRepository extends JpaRepository<ServiceChannel, String> {
	public List<ServiceChannel> findByApiTypeOrderByChannelNameAsc(String apiType);

	@Query(value = "select sc from ServiceChannel sc where id = :id")
	public List<ServiceChannel> fetchListById(String id);

	public ServiceChannel findByIdAndVersionNo(String id, int versionNo);

	public ServiceChannel findByIdAndAuthorizedStatus(String id, String authStatus);

	public void deleteByIdAndVersionNoAndAuthorizedStatus(String id, int versionNo, String authStatus);

	public void deleteByIdAndVersionNo(String channelId, int versionNo);

	public ServiceChannel findByClientIdAndClientSecret(String clientId, String clientSecret);

	public ServiceChannel findByClientId(String clientId);
	    
}
