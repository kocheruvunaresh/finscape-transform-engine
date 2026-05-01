package com.finscape.xmltransformer.service;

import org.springframework.stereotype.Service;

import com.finscape.commonlib.dto.ChannelOperationDTO;

@Service
public interface ChannelOperationService {

	public ChannelOperationDTO retrieveChannelDetails(String apiKey);
}
