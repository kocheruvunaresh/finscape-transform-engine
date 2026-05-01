package com.finscape.configurator.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finscape.commonlib.model.ChannelOperation;
import com.finscape.commonlib.repository.ChannelOperationRepository;

@Service
public class ChannelOperationService {
	static Logger logger = LoggerFactory.getLogger(ChannelOperationService.class);

	@Autowired
	ChannelOperationRepository channelOperationRepository;

	public ChannelOperation saveChannelOperation(ChannelOperation channelOperation) {
		return channelOperationRepository.save(channelOperation);
	}

	public List<ChannelOperation> saveAllChannelOperations(List<ChannelOperation> channelOperation) {
		return channelOperationRepository.saveAll(channelOperation);
	}

	public List<ChannelOperation> getChannelOperations(String channelId) {
		return channelOperationRepository.findAllByChannelId(channelId);
	}
	
	public List<ChannelOperation> getChannelOperationsData(String channelId, int versionNo) {
		 List<ChannelOperation> channelData = channelOperationRepository.findAllByChannelIdAndVersionNo(channelId,versionNo);
		 return channelData;
	}

	public ChannelOperation getChannelOperation(String operationId) {
		return channelOperationRepository.getOne(operationId);
	}

	public void deleteChannelOperation(String operationId) {
		channelOperationRepository.deleteById(operationId);
	}

}
