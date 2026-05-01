package com.finscape.commonlib.repository;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.ChannelOperation;

@Repository
@Transactional
public interface ChannelOperationRepository extends JpaRepository<ChannelOperation, String> {

	List<ChannelOperation> findAllByChannelId(String channelId);

	void deleteByChannelId(String channelId);

	List<ChannelOperation> findByChannelIdAndVersionNo(String channelId, int versionNo);

	List<ChannelOperation> findAllByChannelIdAndVersionNo(String channelId, int versionNo);

	void deleteByChannelIdAndVersionNo(String id, int versionNo);

	void deleteByIdAndVersionNo(String id, Integer versionNo);
	
	public static final String GET_CHANNEL_DETAILS = "select channel_name, service_name, operation_name, version, expiration_date, active, IP_WHITELIST_FLAG, chop.channel_id, cha.rate_limit_type, chop.api_rate_limit from channel_operation chop, channel cha where chop.channel_id  = cha.id and  api_key= :apiKey ";

	@Cacheable(value = "ChannelOperationByKey", key = " #root.methodName + #apiKey", unless = "#apiKey==null or #apiKey.length()==0")
	@Query(value = GET_CHANNEL_DETAILS, nativeQuery = true)
	public List<Object[]> retrieveChannelDetails(@Param("apiKey") String apiKey);


}
