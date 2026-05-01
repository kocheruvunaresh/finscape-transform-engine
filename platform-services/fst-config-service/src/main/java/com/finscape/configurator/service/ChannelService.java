package com.finscape.configurator.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import com.google.common.collect.Sets;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.utils.ApplicationConstants;
import com.finscape.commonlib.model.ChannelOperation;
import com.finscape.commonlib.model.ChannelOperationHistory;
import com.finscape.commonlib.model.ChannelWithOperations;
import com.finscape.commonlib.model.Operation;
import com.finscape.commonlib.model.ServiceChannel;
import com.finscape.commonlib.model.ServiceChannelHistory;
import com.finscape.commonlib.repository.ChannelOperationHisRepository;
import com.finscape.commonlib.repository.ChannelOperationRepository;
import com.finscape.commonlib.repository.OperationRepository;
import com.finscape.commonlib.repository.ServiceChannelHistoryRepository;
import com.finscape.commonlib.repository.ServiceChannelRepository;
import com.finscape.commonlib.request.ChannelRequest;

@Service
public class ChannelService {
	static Logger logger = LoggerFactory.getLogger(ChannelService.class);

	@Autowired
	ServiceChannelRepository channelRepository;

	@Autowired
	ChannelOperationRepository channelOperationRepository;

	@Autowired
	OperationRepository operationRepository;

	@Autowired
	ServiceChannelHistoryRepository channelHistoryRepo;

	@Autowired
	PlatformTransactionManager transactionManager;

	@Autowired
	ChannelOperationHisRepository channalOpnHisRepo;

	public ServiceChannel saveChannel(ServiceChannel serviceChannel) {
		return channelRepository.save(serviceChannel);
	}

	public ServiceChannel getChannel(String channelId, int versionNo) {
//		return channelRepository.getOne(channelId);
		return channelRepository.findByIdAndVersionNo(channelId, versionNo);
	}

	public ServiceChannel updateChannel(ServiceChannel serviceChannel) {
		return channelRepository.save(serviceChannel);
	}

	@Transactional
	public void deleteChannel(String channelId, int versionNo) throws RecordNotFoundException {
		ServiceChannel channelEntity = null;
		try {
			channelEntity = channelRepository.findByIdAndVersionNo(channelId, versionNo);

		} catch (Exception e) {
			e.printStackTrace();
		}
		if (channelEntity == null) {
			throw new RecordNotFoundException("No record found : " + channelId);
		} else {
			try {
				ServiceChannelHistory channelHisEntity = new ServiceChannelHistory();
				channelHisEntity.setId(channelEntity.getId());
				channelHisEntity.setChannelName(channelEntity.getChannelName());
				channelHisEntity.setDescription(channelEntity.getDescription());
				channelHisEntity.setApiType(channelEntity.getApiType());
				channelHisEntity.setSubscriptionType(channelEntity.getSubscriptionType());
				channelHisEntity.setModifiedBy(channelEntity.getModifiedBy());
				channelHisEntity.setUpdatedDate(channelEntity.getUpdatedDate());
				channelHisEntity.setAuthorizedBy(channelEntity.getAuthorizedBy());
				channelHisEntity.setAuthorizedDate(channelEntity.getAuthorizedDate());
				channelHisEntity.setAuthorizedStatus(channelEntity.getAuthorizedStatus());
				channelHisEntity.setVersionNo(channelEntity.getVersionNo());
				channelHisEntity.setCreatedBy(channelEntity.getCreatedBy());
				channelHisEntity.setCreatedDate(channelEntity.getCreatedDate());
				channelHisEntity.setModifiedBy(channelEntity.getModifiedBy());
				channelHisEntity.setUpdatedDate(channelEntity.getUpdatedDate());

				channelHistoryRepo.save(channelHisEntity);

				List<ChannelOperation> channelOperationlist = channelOperationRepository
						.findByChannelIdAndVersionNo(channelEntity.getId(), channelEntity.getVersionNo());

				List<ChannelOperationHistory> channelOperationHistoryList = new ArrayList<>();

				for (ChannelOperation channelOpnHis : channelOperationlist) {
					ChannelOperationHistory channelOperationHistory = new ChannelOperationHistory();
					channelOperationHistory.setId(channelOpnHis.getId());
					channelOperationHistory.setApiName(channelOpnHis.getApiName());
					channelOperationHistory.setApiKey(channelOpnHis.getApiKey());
					channelOperationHistory.setOperationId(channelOpnHis.getOperationId());
					channelOperationHistory.setOperationName(channelOpnHis.getOperationName());
					channelOperationHistory.setExpirationDate(channelOpnHis.getExpirationDate());
					channelOperationHistory.setApiRateLimit(channelOpnHis.getApiRateLimit());
					channelOperationHistory.setServiceId(channelOpnHis.getServiceId());
					channelOperationHistory.setServiceName(channelOpnHis.getServiceName());
					channelOperationHistory.setAppOperationName(channelOpnHis.getAppOperationName());
					channelOperationHistory.setVersion(channelOpnHis.getVersion());
					channelOperationHistory.setActive(channelOpnHis.getActive());
					channelOperationHistory.setStatus(channelOpnHis.getStatus());
					channelOperationHistory.setCreatedDate(channelOpnHis.getCreatedDate());
					channelOperationHistory.setCreatedBy(channelOpnHis.getCreatedBy());
					channelOperationHistory.setUpdatedDate(channelOpnHis.getUpdatedDate());
					channelOperationHistory.setModifiedBy(channelOpnHis.getModifiedBy());
					channelOperationHistory.setVersionNo(channelOpnHis.getVersionNo());
					channelOperationHistory.setChannelId(channelOpnHis.getChannel().getId());
					channelOperationHistoryList.add(channelOperationHistory);
				}
				channalOpnHisRepo.saveAll(channelOperationHistoryList);
				channelHistoryRepo.save(channelHisEntity);

				channelRepository.deleteByIdAndVersionNo(channelEntity.getId(), channelEntity.getVersionNo());
				channelOperationRepository.deleteByChannelIdAndVersionNo(channelEntity.getId(),
						channelEntity.getVersionNo());

			} catch (Exception e) {
				e.printStackTrace();
				throw new RecordNotFoundException("Record not deleted" + channelId);

			}
		}

	}

	public List<ServiceChannel> getExternalChannels() {
		return channelRepository.findByApiTypeOrderByChannelNameAsc("External");
	}

	public List<ServiceChannel> getAllChannels() {
		return channelRepository.findAll();
	}

	public Set<Operation> getOperationsByService(String serviceId) {
		Set<Operation> operations = new HashSet<Operation>();
		try {
			List<Object[]> allOps = operationRepository.getOpertionByServiceId(serviceId);
			operations = Sets.newHashSet(mapOperations(allOps));
		} catch (Exception e) {
			logger.error("Unable to get operations by service due to :: ", e);
		}
		return operations;
	}

	public List<ChannelWithOperations> getChannelWithOperations() {
		int count = 1;
		List<ChannelWithOperations> channelsWithOperation = new ArrayList<ChannelWithOperations>();
		List<ChannelOperation> allChannels = channelOperationRepository.findAll();
		// List<Operation> allOperations =
		// operationRepository.findAll().stream().filter(operation ->
		// operation.getAppOperationName()!=null).collect(Collectors.toList());

		List<Object[]> allOps = operationRepository.getAllOperations();
		List<Operation> allOperations = mapOperations(allOps);

		ChannelWithOperations channelWithOperations = new ChannelWithOperations();
		channelWithOperations.setChannelName("All");
		channelWithOperations.setChannelId("All");
		Operation firstOperation = getFirstOperation();
		allOperations.add(0, firstOperation);
		channelWithOperations.setOperations(allOperations);
		channelsWithOperation.add(channelWithOperations);

		if (allChannels != null && allChannels.size() > 0) {
			if (allOperations != null && allOperations.size() > 0) {
				count++;
				for (Operation operation : allOperations) {
					ServiceChannel serviceChannel = getChannelOfOperation(allChannels, operation);
					if (serviceChannel != null) {
						ChannelWithOperations existingChannelWithOp = getAlreadyAddedChannel(channelsWithOperation,
								serviceChannel.getId());
						if (existingChannelWithOp != null) {
							existingChannelWithOp.getOperations().add(operation);
						} else {
							channelWithOperations = new ChannelWithOperations();
							channelWithOperations.setChannelName(serviceChannel.getChannelName());
							channelWithOperations.setChannelId(serviceChannel.getId());
//							channelWithOperations.getOperations().add(getFirstOperation());
							channelWithOperations.getOperations().add(operation);
							channelsWithOperation.add(channelWithOperations);
						}
					} else {
						logger.info("service channel not found for operation :: ", operation.getApiName());
					}
				}
			}
		}

		return channelsWithOperation;
	}

	private List<Operation> mapOperations(List<Object[]> allOps) {
		List<Operation> allOperations = new ArrayList<Operation>();
		try {
			if (allOps != null && allOps.size() > 0) {
				for (Object[] arr : allOps) {
					if (arr.length > 0) {
						Operation operation = new Operation();
						operation.setOperationId(arr[0] == null ? "" : (String) arr[0]);
						operation.setApiName(arr[1] == null ? "" : (String) arr[1]);
						operation.setAppOperationName(arr[2] == null ? "" : (String) arr[2]);
						operation.setApiDescription(arr[3] == null ? "" : (String) arr[3]);
						operation.setName(arr[4] == null ? "" : (String) arr[4]);
						operation.setSoapAction(arr[5] == null ? "" : (String) arr[5]);
						operation.setServicedefinition_serviceid(arr[6] == null ? "" : (String) arr[6]);
						operation.setRequestClass(arr[7] == null ? "" : (String) arr[7]);
						operation.setResponseClass(arr[8] == null ? "" : (String) arr[8]);
						allOperations.add(operation);
					}
				}
			}
		} catch (Exception e) {
			logger.error("Unable to get all operation at map operation method due to ::", e);
		}

		return allOperations;
	}

	public Operation getFirstOperation() {
		Operation operation = new Operation();
		operation.setOperationId("All");
		operation.setApiName("All");
		operation.setAppOperationName("All");
		return operation;
	}

	public ServiceChannel getChannelOfOperation(List<ChannelOperation> channelOperations, Operation operation) {
		ServiceChannel serviceChannel = null;

		if (channelOperations != null && channelOperations.size() > 0) {
			for (ChannelOperation channelOperation : channelOperations) {
				if (operation.getOperationId().equalsIgnoreCase(channelOperation.getOperationId())) {
					return channelOperation.getChannel();
				}
			}
		}

		return serviceChannel;
	}

	public ChannelWithOperations getAlreadyAddedChannel(List<ChannelWithOperations> channelsWithOperation,
			String channelId) {
		ChannelWithOperations channelWithOperations = null;

		if (channelsWithOperation != null && channelsWithOperation.size() > 0) {
			for (ChannelWithOperations cOperation : channelsWithOperation) {
				if (channelId.equalsIgnoreCase(cOperation.getChannelId())) {
					return cOperation;
				}
			}
		}

		return channelWithOperations;
	}

	@Transactional
	public ResponseEntity<Object> authorizeChannel(ChannelRequest request) {
		logger.info("*****ChannelService.authorizeChannel*****");
		ResponseEntity<Object> resp = null;
		ServiceChannel channelEntity = null;
		ServiceChannel authStatusRowPresent = null;

		try {
			channelEntity = channelRepository.findByIdAndVersionNo(request.getId(), request.getVersionNo());

			if (channelEntity == null) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"success\",\"message\":\"Channel not found matching with this version No..!\"}",
						HttpStatus.BAD_REQUEST);

			}
		} catch (Exception ex) {
			logger.error("Exception in findByIdAndVersionNo()", ex);

			resp = new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Unable to fetch the details..!\"}", HttpStatus.BAD_REQUEST);
		}

		if (channelEntity != null) {
			if (request.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {

				try {
					channelEntity.setAuthorizedBy(request.getUserId());
					channelEntity.setAuthorizedDate(new Date());
					channelEntity.setAuthorizedStatus(request.getAuthorizedStatus());
					channelEntity.setModifiedBy(request.getUserId());
					channelEntity.setUpdatedDate(new Date());
					channelRepository.save(channelEntity);

					ServiceChannelHistory channelHisEntity = new ServiceChannelHistory();
					channelHisEntity.setId(channelEntity.getId());
					channelHisEntity.setChannelName(channelEntity.getChannelName());
					channelHisEntity.setDescription(channelEntity.getDescription());
					channelHisEntity.setApiType(channelEntity.getApiType());
					channelHisEntity.setSubscriptionType(channelEntity.getSubscriptionType());
					channelHisEntity.setModifiedBy(channelEntity.getModifiedBy());
					channelHisEntity.setUpdatedDate(channelEntity.getUpdatedDate());
					channelHisEntity.setAuthorizedBy(channelEntity.getAuthorizedBy());
					channelHisEntity.setAuthorizedDate(channelEntity.getAuthorizedDate());
					channelHisEntity.setAuthorizedStatus(channelEntity.getAuthorizedStatus());
					channelHisEntity.setClientId(channelEntity.getClientId());
					channelHisEntity.setClientSecret(channelEntity.getClientSecret());
					channelHisEntity.setClientSecretRaw(channelEntity.getClientSecretRaw());
					channelHisEntity.setVersionNo(channelEntity.getVersionNo());
					channelHisEntity.setCreatedBy(channelEntity.getCreatedBy());
					channelHisEntity.setCreatedDate(channelEntity.getCreatedDate());
					channelHisEntity.setModifiedBy(channelEntity.getModifiedBy());
					channelHisEntity.setUpdatedDate(channelEntity.getUpdatedDate());
					channelHisEntity.setOperation(channelEntity.getOperation());

					channelHistoryRepo.save(channelHisEntity);

					List<ChannelOperation> channelOperationlist = channelOperationRepository
							.findByChannelIdAndVersionNo(channelEntity.getId(), channelEntity.getVersionNo());
					List<ChannelOperationHistory> channelOperationHistoryList = new ArrayList<>();

					for (ChannelOperation channelOpn : channelOperationlist) {
						ChannelOperationHistory channelOperationHistory = new ChannelOperationHistory();
						channelOperationHistory.setId(channelOpn.getId());
						channelOperationHistory.setApiName(channelOpn.getApiName());
						channelOperationHistory.setApiKey(channelOpn.getApiKey());
						channelOperationHistory.setOperationId(channelOpn.getOperationId());
						channelOperationHistory.setOperationName(channelOpn.getOperationName());
						channelOperationHistory.setExpirationDate(channelOpn.getExpirationDate());
						channelOperationHistory.setApiRateLimit(channelOpn.getApiRateLimit());
						channelOperationHistory.setServiceId(channelOpn.getServiceId());
						channelOperationHistory.setServiceName(channelOpn.getServiceName());
						channelOperationHistory.setAppOperationName(channelOpn.getAppOperationName());
						channelOperationHistory.setVersion(channelOpn.getVersion());
						channelOperationHistory.setVersionNo(channelOpn.getVersionNo());
						channelOperationHistory.setActive(channelOpn.getActive());
						channelOperationHistory.setStatus(channelOpn.getStatus());
						channelOperationHistory.setCreatedDate(channelOpn.getCreatedDate());
						channelOperationHistory.setCreatedBy(channelOpn.getCreatedBy());
						channelOperationHistory.setUpdatedDate(channelOpn.getUpdatedDate());
						channelOperationHistory.setModifiedBy(channelOpn.getModifiedBy());
						channelOperationHistory.setChannelId(channelHisEntity.getId());
						channelOperationHistoryList.add(channelOperationHistory);
					}
					channelHistoryRepo.save(channelHisEntity);
					channalOpnHisRepo.saveAll(channelOperationHistoryList);
					

					channelRepository.deleteByIdAndVersionNo(channelEntity.getId(), channelEntity.getVersionNo());

					channelOperationRepository.deleteByChannelIdAndVersionNo(channelEntity.getId(),
							channelEntity.getVersionNo());

					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Channel rejected successfully...!\"}",
							HttpStatus.OK);

				} catch (Exception e) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Channel rejected failed...!\"}",
							HttpStatus.BAD_REQUEST);

				}
			} else if (channelEntity.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {

				resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Channel already authorized.!\"}",
						new HttpHeaders(), HttpStatus.BAD_REQUEST);
			} else {
				try {
					authStatusRowPresent = channelRepository.findByIdAndAuthorizedStatus(request.getId(),
							ApplicationConstants.AUTH_STATUS);

				} catch (Exception ex1) {
					logger.error("Exception in findByIdAndAuthorizedStatus()", ex1);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Unable to fetch the Channel, please contact team...!\"}",
							HttpStatus.BAD_REQUEST);
				}

				channelEntity.setAuthorizedBy(request.getUserId());
				channelEntity.setAuthorizedDate(new Date());
				channelEntity.setAuthorizedStatus(ApplicationConstants.AUTH_STATUS);
				channelEntity.setModifiedBy(request.getUserId());
				channelEntity.setUpdatedDate(new Date());

				if (authStatusRowPresent == null) {
					try {
						channelRepository.save(channelEntity);

						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Channel authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex4) {
						logger.error("Unable to save user", ex4);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"Channel failed to save..!\"}", new HttpHeaders(),
								HttpStatus.BAD_REQUEST);

					}
				} else {
					TransactionStatus transactionStatus = null;
					try {
						DefaultTransactionDefinition def = new DefaultTransactionDefinition();
						def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
						transactionStatus = transactionManager.getTransaction(def);

						ServiceChannelHistory channelHisEntity = new ServiceChannelHistory();
						channelHisEntity.setId(authStatusRowPresent.getId());
						channelHisEntity.setChannelName(authStatusRowPresent.getChannelName());
						channelHisEntity.setDescription(authStatusRowPresent.getDescription());
						channelHisEntity.setApiType(authStatusRowPresent.getApiType());
						channelHisEntity.setSubscriptionType(authStatusRowPresent.getSubscriptionType());
						channelHisEntity.setModifiedBy(authStatusRowPresent.getModifiedBy());
						channelHisEntity.setUpdatedDate(authStatusRowPresent.getUpdatedDate());
						channelHisEntity.setAuthorizedBy(authStatusRowPresent.getAuthorizedBy());
						channelHisEntity.setAuthorizedDate(authStatusRowPresent.getAuthorizedDate());
						channelHisEntity.setAuthorizedStatus(authStatusRowPresent.getAuthorizedStatus());
						channelHisEntity.setClientId(authStatusRowPresent.getClientId());
						channelHisEntity.setClientSecret(authStatusRowPresent.getClientSecret());
						channelHisEntity.setClientSecretRaw(authStatusRowPresent.getClientSecretRaw());
						channelHisEntity.setVersionNo(authStatusRowPresent.getVersionNo());
						channelHisEntity.setCreatedBy(authStatusRowPresent.getCreatedBy());
						channelHisEntity.setCreatedDate(authStatusRowPresent.getCreatedDate());
						channelHisEntity.setOperation(authStatusRowPresent.getOperation());

						try {
							channelEntity.setModifiedBy(request.getUserId());
							channelEntity.setUpdatedDate(new Date());
							channelRepository.save(channelEntity);

							List<ChannelOperation> channelOperationlist = channelOperationRepository
									.findByChannelIdAndVersionNo(authStatusRowPresent.getId(),
											authStatusRowPresent.getVersionNo());
							List<ChannelOperationHistory> channelOperationHistoryList = new ArrayList<>();

							for (ChannelOperation channelOpnHis : channelOperationlist) {
								ChannelOperationHistory channelOperationHistory = new ChannelOperationHistory();
								channelOperationHistory.setId(channelOpnHis.getId());
								channelOperationHistory.setApiName(channelOpnHis.getApiName());
								channelOperationHistory.setApiKey(channelOpnHis.getApiKey());
								channelOperationHistory.setOperationId(channelOpnHis.getOperationId());
								channelOperationHistory.setOperationName(channelOpnHis.getOperationName());
								channelOperationHistory.setExpirationDate(channelOpnHis.getExpirationDate());
								channelOperationHistory.setApiRateLimit(channelOpnHis.getApiRateLimit());
								channelOperationHistory.setServiceId(channelOpnHis.getServiceId());
								channelOperationHistory.setServiceName(channelOpnHis.getServiceName());
								channelOperationHistory.setAppOperationName(channelOpnHis.getAppOperationName());
								channelOperationHistory.setVersion(channelOpnHis.getVersion());
								channelOperationHistory.setVersionNo(channelOpnHis.getVersionNo());
								channelOperationHistory.setActive(channelOpnHis.getActive());
								channelOperationHistory.setStatus(channelOpnHis.getStatus());
								channelOperationHistory.setCreatedDate(channelOpnHis.getCreatedDate());
								channelOperationHistory.setCreatedBy(channelOpnHis.getCreatedBy());
								channelOperationHistory.setUpdatedDate(channelOpnHis.getUpdatedDate());
								channelOperationHistory.setModifiedBy(channelOpnHis.getModifiedBy());
								channelOperationHistory.setChannelId(channelHisEntity.getId());
								channelOperationHistoryList.add(channelOperationHistory);
							}
							channelHistoryRepo.save(channelHisEntity);

							channalOpnHisRepo.saveAll(channelOperationHistoryList);

							channelRepository.deleteByIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getId(),
									authStatusRowPresent.getVersionNo(), ApplicationConstants.AUTH_STATUS);

							channelOperationRepository.deleteByChannelIdAndVersionNo(authStatusRowPresent.getId(),
									authStatusRowPresent.getVersionNo());

							if ("D".equals(channelEntity.getOperation())) {

								channelRepository.deleteByIdAndVersionNoAndAuthorizedStatus(
										authStatusRowPresent.getId(), authStatusRowPresent.getVersionNo() + 1,
										ApplicationConstants.AUTH_STATUS);
							}
							transactionManager.commit(transactionStatus);
						} catch (Exception e) {
							logger.error("exception - ", e);
						}
						return new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Channel authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex2) {
						if (transactionStatus != null) {
							transactionManager.rollback(transactionStatus);
						}
						logger.error("Unable to save Channel", ex2);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Channel authorized Successfully..!\"}",
								HttpStatus.OK);

					}
				}
			}
		} else {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Channel not found..!\"}",
					HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

}
