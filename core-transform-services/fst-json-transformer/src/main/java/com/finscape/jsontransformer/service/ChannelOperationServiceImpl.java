package com.finscape.jsontransformer.service;

import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finscape.commonlib.dto.ChannelOperationDTO;
import com.finscape.commonlib.repository.ChannelOperationRepository;

@Service
public class ChannelOperationServiceImpl implements ChannelOperationService {

	private static Logger logger = LoggerFactory.getLogger(ChannelOperationServiceImpl.class);

	@Autowired
	private ChannelOperationRepository repository;

	@Override
	public ChannelOperationDTO retrieveChannelDetails(String apiKey) {

		List<Object[]> results = repository.retrieveChannelDetails(apiKey);
		ChannelOperationDTO channelOperationDTO = null;
		try {
			if (results != null && !results.isEmpty()) {
				Object[] result = results.get(0);
				channelOperationDTO = new ChannelOperationDTO();
				channelOperationDTO.setChannelName(result[0] != null ? (String) result[0] : null);
				channelOperationDTO.setServiceName(result[1] != null ? (String) result[1] : null);
				channelOperationDTO.setOperationName(result[2] != null ? (String) result[2] : null);
				channelOperationDTO.setVersion(result[3] != null ? String.valueOf(result[3]) : null);
				channelOperationDTO.setExpirationDate(result[4] != null ? (Date) result[4] : null);
				channelOperationDTO.setActive( result[5] != null ? Integer.parseInt(result[5].toString()) : null);
				channelOperationDTO.setIpWhitelistFlag(result[6] != null ? (String) result[6] : null);
				channelOperationDTO.setChannelId(result[7] != null ? (String) result[7] : null);
				channelOperationDTO.setRateLimitType( result[8] != null ? (String) result[8] : null);
				channelOperationDTO.setRequestAPICount( result[9] != null ? Integer.parseInt( result[9].toString()) : null);
			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}

		return channelOperationDTO;
	}

}
