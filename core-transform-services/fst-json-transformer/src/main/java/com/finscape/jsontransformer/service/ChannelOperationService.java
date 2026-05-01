package com.finscape.jsontransformer.service;

import org.springframework.stereotype.Service;

import com.finscape.commonlib.dto.ChannelOperationDTO;

@Service
public interface ChannelOperationService {

	public ChannelOperationDTO retrieveChannelDetails(String apiKey);
}
