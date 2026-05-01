package com.finscape.configurator.controller;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finscape.configurator.cache.CacheClearTask;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.service.ChannelOperationService;
import com.finscape.configurator.service.ChannelService;
import com.finscape.configurator.utils.ApplicationConstants;
import com.finscape.commonlib.model.ChannelOperation;
import com.finscape.commonlib.model.ChannelWithOperations;
import com.finscape.commonlib.model.ServiceChannel;
import com.finscape.commonlib.repository.ChannelOperationRepository;
import com.finscape.commonlib.repository.ServiceChannelRepository;
import com.finscape.commonlib.request.ChannelRequest;

@RestController
@RequestMapping("/channel")
@CrossOrigin
public class ChannelController {

	static Logger logger = LoggerFactory.getLogger(ChannelController.class);

	@Autowired
	ChannelService channelService;

	@Autowired
	ChannelOperationService operationService;

	@Autowired
	BCryptPasswordEncoder passwordEncoder;

	@Autowired
	ServiceChannelRepository channelRepository;
	
	@Autowired
	ChannelOperationRepository channelOperationRepository;

	@Autowired
	CacheClearTask cacheClearTask;

	@PostMapping
	public ResponseEntity<String> createOrUpdate(@RequestBody ChannelRequest request) {
		ServiceChannel channel = new ServiceChannel();
		ObjectMapper objectMapper = new ObjectMapper();
		ServiceChannel serviceChannel = null;
		try {

			if (request.getId() == null) {
				channel.setId(UUID.randomUUID().toString());
				channel.setChannelName(request.getChannelName());
				channel.setDescription(request.getDescription());
				channel.setApiType(request.getApiType());
				channel.setSubscriptionType(request.getSubscriptionType());
				channel.setRateLimitType( request.getRateLimitType());
				channel.setApiRateLimit( request.getApiRateLimit());
				channel.setClientId(UUID.randomUUID().toString());
				channel.setClientSecretRaw(UUID.randomUUID().toString());
				channel.setClientSecret(passwordEncoder.encode(channel.getClientSecretRaw()));
				channel.setIpWhitelistFlag(request.getIpWhitelistFlag());
				channel.setCreatedBy(request.getUserId());
				channel.setCreatedDate(new Date());
				channel.setVersionNo(1);
				channel.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
			} else {
				if (request.getClientId() == null) {

					logger.info("In ChannelController.createOrUpdate()");
					ResponseEntity<Object> resp = null;
					List<ServiceChannel> channelEntity = null;
					//ServiceChannel channelInitiated = null;
					try {
						channelEntity = channelRepository.fetchListById(request.getId());
					} catch (Exception ex) {
						logger.info("Exception in ChannelController(getById()");
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"Failed to update the Channel...!\"}",
								HttpStatus.BAD_REQUEST);
					}

					for (ServiceChannel userInfo : channelEntity) {
						if (userInfo.getVersionNo() == request.getVersionNo()) {
							channel.setId(userInfo.getId());
							channel.setChannelName(request.getChannelName());
							channel.setDescription(request.getDescription());
							channel.setApiType(request.getApiType());
							channel.setSubscriptionType(request.getSubscriptionType());
							channel.setRateLimitType( request.getRateLimitType());
							channel.setApiRateLimit( request.getApiRateLimit());
							channel.setClientId(userInfo.getClientId());
							channel.setClientSecretRaw(userInfo.getClientSecretRaw());
							channel.setClientSecret(userInfo.getClientSecret());
							channel.setIpWhitelistFlag(request.getIpWhitelistFlag());
							channel.setModifiedBy(request.getUserId());
							channel.setUpdatedDate(new Date());
							channel.setAuthorizedBy(userInfo.getAuthorizedBy());
							channel.setAuthorizedDate(userInfo.getAuthorizedDate());
							channel.setAuthorizedStatus(userInfo.getAuthorizedStatus());
							channel.setVersionNo(userInfo.getVersionNo());
							channel.setCreatedBy(request.getUserId());
							channel.setCreatedDate(new Date());
						}
					}

					if (channelEntity.size() == 1) {
						if (channel.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {

							channel.setId(request.getId());
							channel.setChannelName(request.getChannelName());
							channel.setDescription(request.getDescription());
							channel.setApiType(request.getApiType());
							channel.setSubscriptionType(request.getSubscriptionType());
							channel.setRateLimitType( request.getRateLimitType());
							channel.setApiRateLimit( request.getApiRateLimit());
							channel.setIpWhitelistFlag(request.getIpWhitelistFlag());
							channel.setModifiedBy(request.getUserId());
							channel.setUpdatedDate(new Date());
							channel.setVersionNo(channel.getVersionNo());

							try {
								channelOperationRepository.deleteByChannelIdAndVersionNo(request.getId(), request.getVersionNo());

								channelRepository.save(channel);
								
								return new ResponseEntity<String>(objectMapper.writeValueAsString(channel),
										new HttpHeaders(), HttpStatus.OK);

							} catch (Exception ex6) {

								return new ResponseEntity<String>(
										"{\"status\": \"fail\",\"message\":\"Failed to update the Channel...!\"}",
										new HttpHeaders(), HttpStatus.BAD_REQUEST);

							}
						} else if (channel.getAuthorizedStatus().equals(ApplicationConstants.REJECT_STATUS)) {
							channel.setChannelName(request.getChannelName());
							channel.setDescription(request.getDescription());
							channel.setApiType(request.getApiType());
							channel.setSubscriptionType(request.getSubscriptionType());
							channel.setRateLimitType( request.getRateLimitType());
							channel.setApiRateLimit( request.getApiRateLimit());
							channel.setIpWhitelistFlag(request.getIpWhitelistFlag());
							channel.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
							channel.setModifiedBy(request.getUserId());
							channel.setUpdatedDate(new Date());
							channel.setAuthorizedBy(0);
							channel.setAuthorizedDate(null);

							try {
								channelRepository.save(channel);
								resp = new ResponseEntity<Object>(objectMapper.writeValueAsString(channel), new HttpHeaders(), HttpStatus.OK);
							} catch (Exception ex1) {

								resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Failed to update the Channel......!\"}", HttpStatus.BAD_REQUEST);
							}
						} else if (channel.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
							channel.setChannelName(request.getChannelName());
							channel.setDescription(request.getDescription());
							channel.setApiType(request.getApiType());
							channel.setSubscriptionType(request.getSubscriptionType());
							channel.setRateLimitType( request.getRateLimitType());
							channel.setApiRateLimit( request.getApiRateLimit());
						    channel.setIpWhitelistFlag(request.getIpWhitelistFlag());
							channel.setUpdatedDate(new Date());
							channel.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
							channel.setCreatedBy(request.getUserId());
							channel.setCreatedDate(new Date());
							channel.setModifiedBy(request.getUserId());
							channel.setUpdatedDate(new Date());
							channel.setAuthorizedBy(0);
							channel.setAuthorizedDate(null);
							channel.setVersionNo(request.getVersionNo() + 1);
							channel.setOperation(request.getOperation());
							try {
								cacheClearTask.removeStaticPropertyDetails();

								channelRepository.save(channel);

								List<ChannelOperation> channelOperationlist = channelOperationRepository.findByChannelIdAndVersionNo(request.getId(), request.getVersionNo());
								List<ChannelOperation> channelOperatioNewList = new ArrayList<>();

								for (ChannelOperation channelOpn : channelOperationlist) {
									ChannelOperation channelOperation = new ChannelOperation();
									channelOperation.setId(UUID.randomUUID().toString());
									channelOperation.setApiName(channelOpn.getApiName());
									channelOperation.setApiKey(channelOpn.getApiKey());
									channelOperation.setOperationId(channelOpn.getOperationId());
									channelOperation.setOperationName(channelOpn.getOperationName());
									channelOperation.setExpirationDate(channelOpn.getExpirationDate());
									channelOperation.setApiRateLimit(channelOpn.getApiRateLimit());
									channelOperation.setServiceId(channelOpn.getServiceId());
									channelOperation.setServiceName(channelOpn.getServiceName());
									channelOperation.setAppOperationName(channelOpn.getAppOperationName());
									channelOperation.setVersion(channelOpn.getVersion());
									channelOperation.setVersionNo(channelOpn.getVersionNo() + 1);
									channelOperation.setActive(channelOpn.getActive());
									channelOperation.setStatus(channelOpn.getStatus());
									channelOperation.setCreatedDate(channelOpn.getCreatedDate());
									channelOperation.setCreatedBy(channelOpn.getCreatedBy());
									channelOperation.setUpdatedDate(channelOpn.getUpdatedDate());
									channelOperation.setModifiedBy(channelOpn.getModifiedBy());
									channelOperatioNewList.add(channelOperation);
								}
								if (request.getOperation().equalsIgnoreCase("D")) {
									resp = new ResponseEntity<Object>(
											"{\"status\": \"success\",\"message\":\"Channel Delete operation Intiated successfull...!\"}",
											new HttpHeaders(), HttpStatus.OK);
								} else {
									resp = new ResponseEntity<Object>(
											"{\"status\": \"success\",\"message\":\"Channel updated successfull...!\"}",
											new HttpHeaders(), HttpStatus.OK);
								}
							} catch (Exception ex1) {

								resp = new ResponseEntity<Object>(
										"{\"status\": \"fail\",\"message\":\"Failed to update the Channel......!\"}",
										HttpStatus.BAD_REQUEST);
							}
						}

					} else if (channelEntity.size() == 2) {
						if (channel.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
							throw new RuntimeException(
									"This version Channel cannot be modified, as the updated version is pending for authorization .......!");

						} else if (channel.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
							channel.setChannelName(request.getChannelName());
							channel.setDescription(request.getDescription());
							channel.setApiType(request.getApiType());
							channel.setSubscriptionType(request.getSubscriptionType());
							channel.setRateLimitType( request.getRateLimitType());
							channel.setApiRateLimit( request.getApiRateLimit());
							channel.setIpWhitelistFlag(request.getIpWhitelistFlag());
							channel.setUpdatedDate(new Date());
							channel.setModifiedBy(request.getUserId());

							try {
								channelRepository.save(channel);
								return new ResponseEntity<String>(objectMapper.writeValueAsString(channel),
										new HttpHeaders(), HttpStatus.OK);

							} catch (Exception ex3) {

								return new ResponseEntity<String>(
										"{\"status\": \"fail\",\"message\":\"This operation could not be completed as an error occurred, while saving user details in the database!..!\"}",
										new HttpHeaders(), HttpStatus.BAD_REQUEST);

							}
						}
					} else {

						return new ResponseEntity<String>(objectMapper.writeValueAsString(channel), new HttpHeaders(),
								HttpStatus.BAD_REQUEST);

					}

				}
			}

			serviceChannel = channelService.saveChannel(channel);
			return new ResponseEntity<String>(objectMapper.writeValueAsString(serviceChannel), new HttpHeaders(),
					HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/{id}/{versionNo}")
	public ResponseEntity<ServiceChannel> getId(@PathVariable("id") String channelId,
			@PathVariable("versionNo") int versionNo) throws RecordNotFoundException {
		ServiceChannel entity = channelService.getChannel(channelId, versionNo);
		return new ResponseEntity<ServiceChannel>(entity, new HttpHeaders(), HttpStatus.OK);
	}

//	@GetMapping("{id}/listOperations")
//	public ResponseEntity<List<ChannelOperation>> getChannelOperations(@PathVariable("id") String channelId)
//			throws RecordNotFoundException {
//		List<ChannelOperation> operations = operationService.getChannelOperations(channelId);
//		return new ResponseEntity<List<ChannelOperation>>(operations, new HttpHeaders(), HttpStatus.OK);
//	}
	@GetMapping("{id}/{versionNo}/listOperations")
	public ResponseEntity<List<ChannelOperation>> getChannelOperationsData(@PathVariable("id") String channelId,
			@PathVariable("versionNo") int versionNo) throws RecordNotFoundException {
		List<ChannelOperation> operations = operationService.getChannelOperationsData(channelId, versionNo);
		return new ResponseEntity<List<ChannelOperation>>(operations, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/all")
	public ResponseEntity<List<ServiceChannel>> getId() throws RecordNotFoundException {
		List<ServiceChannel> entity = channelService.getAllChannels();
		return new ResponseEntity<List<ServiceChannel>>(entity, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/getExternalChannels")
	public ResponseEntity<List<ServiceChannel>> getExternalChannels() throws RecordNotFoundException {
		List<ServiceChannel> entity = channelService.getExternalChannels();
		return new ResponseEntity<List<ServiceChannel>>(entity, new HttpHeaders(), HttpStatus.OK);
	}

	@DeleteMapping("/{id}/{versionNo}")
	@Transactional
	public ResponseEntity<String> deleteById(@PathVariable("id") String channelId,
			@PathVariable("versionNo") int versionNo) throws RecordNotFoundException {
		try {
			channelService.deleteChannel(channelId, versionNo);
			cacheClearTask.removeChannelDetails();
			return new ResponseEntity<String>(
					"{\"status\": \"success\", \"message\":\"Channel Deleted Successfully..!\"}", new HttpHeaders(),
					HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<String>("{\"status\": \"fail\", \"message\":\"Failed to Delete Channel..!\"}",
					new HttpHeaders(), HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping("/getChannelWithOperations")
	public ResponseEntity<List<ChannelWithOperations>> getChannelWithOperations() {
		List<ChannelWithOperations> channelWithOperations = channelService.getChannelWithOperations();
		return new ResponseEntity<List<ChannelWithOperations>>(channelWithOperations, new HttpHeaders(), HttpStatus.OK);
	}

	@Transactional
	@PostMapping(value = "/authorize", produces = "application/json")
	public ResponseEntity<Object> authorizeChannel(@RequestBody ChannelRequest request) {
		return channelService.authorizeChannel(request);
	}

}
