package com.finscape.configurator.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;


import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.finscape.configurator.cache.CacheClearTask;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.utils.ApplicationConstants;
import com.finscape.commonlib.dto.BillerMaintenanceDTO;
import com.finscape.commonlib.model.BillerHistoryEntity;
import com.finscape.commonlib.model.BillerMaintenanceEntity;
import com.finscape.commonlib.repository.BillerMaintenanceHistoryRepository;
import com.finscape.commonlib.repository.BillerMaintenanceRepository;
import com.finscape.commonlib.repository.BillerMaintenanceSpecification;
import com.finscape.commonlib.request.BillerMaintenanceRequest;
import com.finscape.commonlib.request.BillerMaintenanceSearch;
import com.finscape.commonlib.request.BillerMaintenanceStatusRequest;

@Service
public class BillerMaintenanceService {

	static Logger logger = LoggerFactory.getLogger(BillerMaintenanceService.class);

	@Autowired
	PlatformTransactionManager transactionManager;

	@Autowired
	BillerMaintenanceRepository billerMaintenanceRepository;

	@Autowired
	BillerMaintenanceHistoryRepository historyRepo;

	@Autowired
	CacheClearTask cacheClearTask;
	
	@Value("${biller.schedulerUrl}")
	private String schedulerUrl;
	
	@Autowired
	private RestTemplate restTemplate;

	public ResponseEntity<Object> addBM(BillerMaintenanceRequest request) {
		ResponseEntity<Object> response = null;
		BillerMaintenanceEntity findByBillerName = billerMaintenanceRepository
				.findByBillerName(request.getBillerName());
		if (findByBillerName == null) {
			Long lastId = null;
			try {
				lastId = (billerMaintenanceRepository.getNextId() == null ? 0 : billerMaintenanceRepository.getNextId()) + 1;
			} catch (Exception ex) {
				logger.error("Unable to fetch user getNextId :", ex);
				List<String> errors = new ArrayList<>();
				errors.add(ex.getMessage());
				response = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Unable to generate the id.\"}", HttpStatus.BAD_REQUEST);
			}
			try {
				BillerMaintenanceEntity entity = new BillerMaintenanceEntity();
				entity.setId(lastId);
				entity.setBillerName(request.getBillerName());
				entity.setBillerDesc(request.getBillerDesc());
				entity.setBillerMoreDetails(request.getBillerMoreDetails());
				entity.setValidationServiceId(request.getValidationServiceId());
				entity.setValidationOperationId(request.getValidationOperationId());
				entity.setNotificationServiceId(request.getNotificationServiceId());
				entity.setNotificationOperationId(request.getNotificationOperationId());
				entity.setNotificationRequiredFlag(request.getNotificationRequiredFlag());
				entity.setEnableNotifications(request.getEnableNotifications());
				if (!"Y".equals(entity.getNotificationRequiredFlag())) {
					entity.setEnableNotifications("N");
				}
				entity.setFlexcubeDbViewName(request.getFlexcubeDbViewName());
				entity.setNotificationType(request.getNotificationType());
				entity.setFileTypeFormat(request.getFileTypeFormat());
				entity.setDownloadReceiptsServiceId(request.getDownloadReceiptsServiceId());
				entity.setDownloadReceiptsOperationId(request.getDownloadReceiptsOperationId());
				entity.setTransferType(request.getTransferType());
				entity.setCreatedBy(request.getUserId());
				entity.setCreatedDate(new Date());
				entity.setVersionNo(1);
				entity.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				entity.setSchedulerTimeDetails(request.getSchedulerTimeDetails());
				entity.setDownloadRecptCronExpn(calculateScheduleTime("downloadReceiptSchedulerTime", request.getSchedulerTimeDetails()));
				entity.setSendNotificationsCronExpn(calculateScheduleTime("sendNotificationSchedulerTime", request.getSchedulerTimeDetails()));
				entity.setActiveStatus(ApplicationConstants.ENABLED);

				try {
					cacheClearTask.removeBillersFromCache();
					billerMaintenanceRepository.save(entity);
				} catch (Exception e) {
					e.printStackTrace();
				}
				response = new ResponseEntity<Object>(
						"{\"status\": \"success\",\"message\":\"Biller Maintenance is added successfully.\"}",
						new HttpHeaders(), HttpStatus.OK);
			} catch (Exception e) {
				response = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Fail to add Biller Maintenance.\"}", new HttpHeaders(),
						HttpStatus.BAD_REQUEST);
			}

		} else {
			response = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Biller Name is already exist..\"}", HttpStatus.BAD_REQUEST);

		}
		return response;

	}

	public Map<String, Object> findPaginated(BillerMaintenanceSearch search, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
		BillerMaintenanceSpecification spec = new BillerMaintenanceSpecification(search);
		Page<BillerMaintenanceEntity> pageResult = null;
		Page<BillerMaintenanceDTO> dtos;
		Map<String, Object> response = new HashMap<>();

		try {
			pageResult = billerMaintenanceRepository.findAll(spec, paging);

			dtos = pageResult.map(obj -> mapper.convertValue(obj, BillerMaintenanceDTO.class));

			response.put("userDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;
	}

	public void deleteBM(Long id, int versionNo) throws RecordNotFoundException {

		BillerMaintenanceEntity billerData = null;
		try {
			billerData = billerMaintenanceRepository.findByIdAndVersionNo(id, versionNo);
		} catch (Exception e) {
			e.printStackTrace();
		}

		if (billerData == null) {
			throw new RecordNotFoundException("No record found : " + id);
		} else {
			try {
				BillerHistoryEntity bllerHis = new BillerHistoryEntity();
				bllerHis.setId(billerData.getId());
				bllerHis.setBillerName(billerData.getBillerName());
				bllerHis.setBillerDesc(billerData.getBillerDesc());
				bllerHis.setBillerMoreDetails(billerData.getBillerMoreDetails());
				bllerHis.setValidationOperationId(billerData.getValidationOperationId());
				bllerHis.setValidationServiceId(billerData.getValidationServiceId());
				bllerHis.setNotificationServiceId(billerData.getNotificationServiceId());
				bllerHis.setNotificationOperationId(billerData.getNotificationOperationId());
				bllerHis.setNotificationRequiredFlag(billerData.getNotificationRequiredFlag());
				bllerHis.setFlexcubeDbViewName(billerData.getFlexcubeDbViewName());
				bllerHis.setNotificationType(billerData.getNotificationType());
				bllerHis.setFileTypeFormat(billerData.getFileTypeFormat());
				bllerHis.setDownloadReceiptsServiceId(billerData.getDownloadReceiptsServiceId());
				bllerHis.setDownloadReceiptsOperationId(billerData.getDownloadReceiptsOperationId());
				bllerHis.setTransferType(billerData.getTransferType());
				bllerHis.setModifiedBy(billerData.getModifiedBy());
				bllerHis.setUpdatedDate(billerData.getUpdatedDate());
				bllerHis.setUpdatedDate(new Date());
				bllerHis.setAuthorizedBy(billerData.getAuthorizedBy());
				bllerHis.setAuthorizedDate(billerData.getAuthorizedDate());
				bllerHis.setAuthorizedStatus(billerData.getAuthorizedStatus());
				bllerHis.setVersionNo(billerData.getVersionNo());
				bllerHis.setCreatedBy(billerData.getCreatedBy());
				bllerHis.setCreatedDate(billerData.getCreatedDate());
				bllerHis.setSchedulerTimeDetails(billerData.getSchedulerTimeDetails());
				bllerHis.setDownloadRecptCronExpn(billerData.getDownloadRecptCronExpn());
				bllerHis.setSendNotificationsCronExpn(billerData.getSendNotificationsCronExpn());
				bllerHis.setActiveStatus(billerData.getActiveStatus());
				historyRepo.save(bllerHis);
				cacheClearTask.removeBillersFromCache();
				billerMaintenanceRepository.deleteByIdAndVersionNo(id, versionNo);
			} catch (Exception e) {

				e.printStackTrace();
				throw new RecordNotFoundException("Record not deleted" + id);
			}
		}
	}

	public ResponseEntity<Object> updateBM(BillerMaintenanceRequest operationObj) {
		logger.info("In BillerMaintenanceService.updateUserDetails()");
		ResponseEntity<Object> resp = null;
		List<BillerMaintenanceEntity> billersList = null;
		try {
			billersList = billerMaintenanceRepository.fetchListById(operationObj.getId());
		} catch (Exception ex) {
			logger.info("Exception in BillerMaintenanceEntityService(getById()");
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Failed to update the Biller...!\"}",
					HttpStatus.BAD_REQUEST);
		}

		BillerMaintenanceEntity newDublicate = new BillerMaintenanceEntity();
		for (BillerMaintenanceEntity billerMaintenanceEntityObj : billersList) {
			if (billerMaintenanceEntityObj.getVersionNo() == operationObj.getVersionNo()) {
				newDublicate.setId(billerMaintenanceEntityObj.getId());
				newDublicate.setBillerName(operationObj.getBillerName());
				newDublicate.setBillerDesc(operationObj.getBillerDesc());
				newDublicate.setBillerMoreDetails(operationObj.getBillerMoreDetails());
				newDublicate.setValidationOperationId(operationObj.getValidationOperationId());
				newDublicate.setValidationServiceId(operationObj.getValidationServiceId());
				newDublicate.setNotificationServiceId(operationObj.getNotificationServiceId());
				newDublicate.setNotificationOperationId(operationObj.getNotificationOperationId());
				newDublicate.setNotificationRequiredFlag(operationObj.getNotificationRequiredFlag());
				newDublicate.setEnableNotifications(operationObj.getEnableNotifications());
				if (!"Y".equals(newDublicate.getNotificationRequiredFlag())) {
					newDublicate.setEnableNotifications("N");
				}
				newDublicate.setFlexcubeDbViewName(operationObj.getFlexcubeDbViewName());
				newDublicate.setNotificationType(operationObj.getNotificationType());
				newDublicate.setFileTypeFormat(operationObj.getFileTypeFormat());
				newDublicate.setDownloadReceiptsServiceId(operationObj.getDownloadReceiptsServiceId());
				newDublicate.setDownloadReceiptsOperationId(operationObj.getDownloadReceiptsOperationId());
				newDublicate.setTransferType(operationObj.getTransferType());
				newDublicate.setModifiedBy(operationObj.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(billerMaintenanceEntityObj.getAuthorizedBy());
				newDublicate.setAuthorizedDate(billerMaintenanceEntityObj.getAuthorizedDate());
				newDublicate.setAuthorizedStatus(billerMaintenanceEntityObj.getAuthorizedStatus());
				newDublicate.setVersionNo(billerMaintenanceEntityObj.getVersionNo());
				newDublicate.setCreatedBy(operationObj.getUserId());
				newDublicate.setCreatedDate(new Date());
				if(operationObj.getSchedulerTimeDetails()!=null && operationObj.getSchedulerTimeDetails().length()>0) {
					newDublicate.setSchedulerTimeDetails(operationObj.getSchedulerTimeDetails());
					newDublicate.setDownloadRecptCronExpn(calculateScheduleTime("downloadReceiptSchedulerTime", operationObj.getSchedulerTimeDetails()));
					newDublicate.setSendNotificationsCronExpn(calculateScheduleTime("sendNotificationSchedulerTime", operationObj.getSchedulerTimeDetails()));
					
				}
				newDublicate.setActiveStatus(billerMaintenanceEntityObj.getActiveStatus());
			}
		}

		if (billersList.size() == 1) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {

				newDublicate.setId(operationObj.getId());
				newDublicate.setBillerName(operationObj.getBillerName());
				newDublicate.setBillerDesc(operationObj.getBillerDesc());
				newDublicate.setBillerMoreDetails(operationObj.getBillerMoreDetails());
				newDublicate.setValidationOperationId(operationObj.getValidationOperationId());
				newDublicate.setValidationServiceId(operationObj.getValidationServiceId());
				newDublicate.setNotificationServiceId(operationObj.getNotificationServiceId());
				newDublicate.setNotificationOperationId(operationObj.getNotificationOperationId());
				newDublicate.setNotificationRequiredFlag(operationObj.getNotificationRequiredFlag());
				newDublicate.setEnableNotifications(operationObj.getEnableNotifications());
				if (!"Y".equals(newDublicate.getNotificationRequiredFlag())) {
					newDublicate.setEnableNotifications("N");
				}
				newDublicate.setFlexcubeDbViewName(operationObj.getFlexcubeDbViewName());
				newDublicate.setNotificationType(operationObj.getNotificationType());
				newDublicate.setFileTypeFormat(operationObj.getFileTypeFormat());
				newDublicate.setDownloadReceiptsServiceId(operationObj.getDownloadReceiptsServiceId());
				newDublicate.setDownloadReceiptsOperationId(operationObj.getDownloadReceiptsOperationId());
				newDublicate.setTransferType(operationObj.getTransferType());
				newDublicate.setModifiedBy(operationObj.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setVersionNo(newDublicate.getVersionNo());
				newDublicate.setSchedulerTimeDetails(operationObj.getSchedulerTimeDetails());
				newDublicate.setDownloadRecptCronExpn(calculateScheduleTime("downloadReceiptSchedulerTime", operationObj.getSchedulerTimeDetails()));
				newDublicate.setSendNotificationsCronExpn(calculateScheduleTime("sendNotificationSchedulerTime", operationObj.getSchedulerTimeDetails()));
				newDublicate.setActiveStatus(newDublicate.getActiveStatus());
				try {
					billerMaintenanceRepository.save(newDublicate);
				
					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Biller updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex6) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the BillerList...!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.REJECT_STATUS)) {
				newDublicate.setBillerName(operationObj.getBillerName());
				newDublicate.setBillerDesc(operationObj.getBillerDesc());
				newDublicate.setBillerMoreDetails(operationObj.getBillerMoreDetails());
				newDublicate.setValidationOperationId(operationObj.getValidationOperationId());
				newDublicate.setValidationServiceId(operationObj.getValidationServiceId());
				newDublicate.setNotificationServiceId(operationObj.getNotificationServiceId());
				newDublicate.setNotificationOperationId(operationObj.getNotificationOperationId());
				newDublicate.setNotificationRequiredFlag(operationObj.getNotificationRequiredFlag());
				newDublicate.setEnableNotifications(operationObj.getEnableNotifications());
				if (!"Y".equals(newDublicate.getNotificationRequiredFlag())) {
					newDublicate.setEnableNotifications("N");
				}
				newDublicate.setFlexcubeDbViewName(operationObj.getFlexcubeDbViewName());
				newDublicate.setNotificationType(operationObj.getNotificationType());
				newDublicate.setFileTypeFormat(operationObj.getFileTypeFormat());
				newDublicate.setDownloadReceiptsServiceId(operationObj.getDownloadReceiptsServiceId());
				newDublicate.setDownloadReceiptsOperationId(operationObj.getDownloadReceiptsOperationId());
				newDublicate.setTransferType(operationObj.getTransferType());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(operationObj.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setSchedulerTimeDetails(operationObj.getSchedulerTimeDetails());
				newDublicate.setDownloadRecptCronExpn(calculateScheduleTime("downloadReceiptSchedulerTime", operationObj.getSchedulerTimeDetails()));
				newDublicate.setSendNotificationsCronExpn(calculateScheduleTime("sendNotificationSchedulerTime", operationObj.getSchedulerTimeDetails()));
				newDublicate.setActiveStatus(newDublicate.getActiveStatus());
				try {
					billerMaintenanceRepository.save(newDublicate);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"BillerList updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the BillerList...!\"}",
							HttpStatus.BAD_REQUEST);
				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				newDublicate.setBillerName(operationObj.getBillerName());
				newDublicate.setBillerDesc(operationObj.getBillerDesc());
				newDublicate.setBillerMoreDetails(operationObj.getBillerMoreDetails());
				newDublicate.setValidationOperationId(operationObj.getValidationOperationId());
				newDublicate.setValidationServiceId(operationObj.getValidationServiceId());
				newDublicate.setNotificationServiceId(operationObj.getNotificationServiceId());
				newDublicate.setNotificationOperationId(operationObj.getNotificationOperationId());
				newDublicate.setNotificationRequiredFlag(operationObj.getNotificationRequiredFlag());
				newDublicate.setEnableNotifications(operationObj.getEnableNotifications());
				if (!"Y".equals(newDublicate.getNotificationRequiredFlag())) {
					newDublicate.setEnableNotifications("N");
				}
				newDublicate.setFlexcubeDbViewName(operationObj.getFlexcubeDbViewName());
				newDublicate.setNotificationType(operationObj.getNotificationType());
				newDublicate.setFileTypeFormat(operationObj.getFileTypeFormat());
				newDublicate.setDownloadReceiptsServiceId(operationObj.getDownloadReceiptsServiceId());
				newDublicate.setDownloadReceiptsOperationId(operationObj.getDownloadReceiptsOperationId());
				newDublicate.setTransferType(operationObj.getTransferType());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setCreatedBy(operationObj.getUserId());
				newDublicate.setCreatedDate(new Date());
				newDublicate.setModifiedBy(operationObj.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setVersionNo(operationObj.getVersionNo() + 1);
				newDublicate.setOperation(operationObj.getOperation());
				if(operationObj.getSchedulerTimeDetails()!=null && operationObj.getSchedulerTimeDetails().length()>0) {
					newDublicate.setSchedulerTimeDetails(operationObj.getSchedulerTimeDetails());
					newDublicate.setDownloadRecptCronExpn(calculateScheduleTime("downloadReceiptSchedulerTime", operationObj.getSchedulerTimeDetails()));
					newDublicate.setSendNotificationsCronExpn(calculateScheduleTime("sendNotificationSchedulerTime", operationObj.getSchedulerTimeDetails()));
				}
				newDublicate.setActiveStatus(newDublicate.getActiveStatus());

				try {
					cacheClearTask.removeBillersFromCache();
					billerMaintenanceRepository.save(newDublicate);

					if (operationObj.getOperation().equalsIgnoreCase("D")) {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Biller maintenance Operation Initiated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					} else {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Biller updated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					}

				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Biller......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			}

		} else if (billersList.size() == 2) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"This version Biller cannot be modified, as the updated version is pending for authorization.......!\"}",
						HttpStatus.BAD_REQUEST);

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
				newDublicate.setBillerName(operationObj.getBillerName());
				newDublicate.setBillerDesc(operationObj.getBillerDesc());
				newDublicate.setBillerMoreDetails(operationObj.getBillerMoreDetails());
				newDublicate.setValidationOperationId(operationObj.getValidationOperationId());
				newDublicate.setValidationServiceId(operationObj.getValidationServiceId());
				newDublicate.setNotificationServiceId(operationObj.getNotificationServiceId());
				newDublicate.setNotificationOperationId(operationObj.getNotificationOperationId());
				newDublicate.setNotificationRequiredFlag(operationObj.getNotificationRequiredFlag());
				newDublicate.setEnableNotifications(operationObj.getEnableNotifications());
				if (!"Y".equals(newDublicate.getNotificationRequiredFlag())) {
					newDublicate.setEnableNotifications("N");
				}
				newDublicate.setFlexcubeDbViewName(operationObj.getFlexcubeDbViewName());
				newDublicate.setNotificationType(operationObj.getNotificationType());
				newDublicate.setFileTypeFormat(operationObj.getFileTypeFormat());
				newDublicate.setDownloadReceiptsServiceId(operationObj.getDownloadReceiptsServiceId());
				newDublicate.setDownloadReceiptsOperationId(operationObj.getDownloadReceiptsOperationId());
				newDublicate.setTransferType(operationObj.getTransferType());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(operationObj.getUserId());
				newDublicate.setSchedulerTimeDetails(operationObj.getSchedulerTimeDetails());
				newDublicate.setDownloadRecptCronExpn(calculateScheduleTime("downloadReceiptSchedulerTime", operationObj.getSchedulerTimeDetails()));
				newDublicate.setSendNotificationsCronExpn(calculateScheduleTime("sendNotificationSchedulerTime", operationObj.getSchedulerTimeDetails()));
				newDublicate.setActiveStatus(ApplicationConstants.ENABLED);

				try {
					billerMaintenanceRepository.save(newDublicate);
					return new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Biller modified successfull..!\"}", new HttpHeaders(), HttpStatus.OK);
				} catch (Exception ex3) {
					return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"This operation could not be completed as an error occurred, while saving user details in the database!..!\"}", new HttpHeaders(), HttpStatus.BAD_REQUEST);
				}
			}
		} else {
			return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Biller and version not found...!\"}", new HttpHeaders(), HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

	public Map<String, Object> findAll(BillerMaintenanceSearch search, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();

		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		BillerMaintenanceSpecification spec = new BillerMaintenanceSpecification(search);
		Page<BillerMaintenanceEntity> pageResult = null;
		Page<BillerMaintenanceDTO> dtos;
		Map<String, Object> response = new HashMap<>();

		try {
			pageResult = billerMaintenanceRepository.findAll(spec, paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, BillerMaintenanceDTO.class));
			response.put("userDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());
		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;
	}

	public ResponseEntity<Object> authorizeBiller(BillerMaintenanceRequest request) {
		logger.info("*****BillerService.authorizeUser*****");
		ResponseEntity<Object> resp = null;
		BillerMaintenanceEntity billerData = null;
		BillerMaintenanceEntity authStatusRowPresent = null;

		try {
			billerData = billerMaintenanceRepository.findByIdAndVersionNo(request.getId(), request.getVersionNo());

			if (billerData == null) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"success\",\"message\":\"Biller not found matching with this version No..!\"}",
						HttpStatus.BAD_REQUEST);

			}
		} catch (Exception ex) {
			logger.error("Exception in findByIdAndVersionNo()", ex);
			resp = new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Unable to fetch the details..!\"}", HttpStatus.BAD_REQUEST);
		}

		if (billerData != null) {
			if (request.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {

				try {
					billerData.setAuthorizedBy(request.getUserId());
					billerData.setAuthorizedDate(new Date());
					billerData.setAuthorizedStatus(request.getAuthorizedStatus());

					billerMaintenanceRepository.save(billerData);

					BillerHistoryEntity bllerMaintainenceHis = new BillerHistoryEntity();
					bllerMaintainenceHis.setId(billerData.getId());
					bllerMaintainenceHis.setBillerName(billerData.getBillerName());
					bllerMaintainenceHis.setBillerDesc(billerData.getBillerDesc());
					bllerMaintainenceHis.setBillerMoreDetails(billerData.getBillerMoreDetails());
					bllerMaintainenceHis.setValidationOperationId(billerData.getValidationOperationId());
					bllerMaintainenceHis.setValidationServiceId(billerData.getValidationServiceId());
					bllerMaintainenceHis.setNotificationServiceId(billerData.getNotificationServiceId());
					bllerMaintainenceHis.setNotificationOperationId(billerData.getNotificationOperationId());
					bllerMaintainenceHis.setNotificationRequiredFlag(billerData.getNotificationRequiredFlag());
					bllerMaintainenceHis.setEnableNotifications(billerData.getEnableNotifications());
					bllerMaintainenceHis.setFlexcubeDbViewName(billerData.getFlexcubeDbViewName());
					bllerMaintainenceHis.setNotificationType(billerData.getNotificationType());
					bllerMaintainenceHis.setFileTypeFormat(billerData.getFileTypeFormat());
					bllerMaintainenceHis.setDownloadReceiptsServiceId(billerData.getDownloadReceiptsServiceId());
					bllerMaintainenceHis.setDownloadReceiptsOperationId(billerData.getDownloadReceiptsOperationId());
					bllerMaintainenceHis.setTransferType(billerData.getTransferType());
					bllerMaintainenceHis.setModifiedBy(billerData.getModifiedBy());
					bllerMaintainenceHis.setUpdatedDate(billerData.getUpdatedDate());
					bllerMaintainenceHis.setUpdatedDate(new Date());
					bllerMaintainenceHis.setAuthorizedBy(billerData.getAuthorizedBy());
					bllerMaintainenceHis.setAuthorizedDate(billerData.getAuthorizedDate());
					bllerMaintainenceHis.setAuthorizedStatus(billerData.getAuthorizedStatus());
					bllerMaintainenceHis.setVersionNo(billerData.getVersionNo());
					bllerMaintainenceHis.setCreatedBy(billerData.getCreatedBy());
					bllerMaintainenceHis.setCreatedDate(billerData.getCreatedDate());
					bllerMaintainenceHis.setOperation(billerData.getOperation());
					bllerMaintainenceHis.setSchedulerTimeDetails(billerData.getSchedulerTimeDetails());
					bllerMaintainenceHis.setDownloadRecptCronExpn(billerData.getDownloadRecptCronExpn());
					bllerMaintainenceHis.setSendNotificationsCronExpn(billerData.getSendNotificationsCronExpn());
					bllerMaintainenceHis.setActiveStatus(billerData.getActiveStatus());
					historyRepo.save(bllerMaintainenceHis);

					billerMaintenanceRepository.deleteByIdAndVersionNoAndAuthorizedStatus(billerData.getId(),
							billerData.getVersionNo(), ApplicationConstants.REJECT_STATUS);

					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Biller rejected successfully...!\"}",
							HttpStatus.OK);

				} catch (Exception e) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Biller rejection failed...!\"}",
							HttpStatus.BAD_REQUEST);

				}
			} else if (billerData.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {

				resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Biller already authorized.!\"}",
						new HttpHeaders(), HttpStatus.BAD_REQUEST);
			} else {
				try {
					authStatusRowPresent = billerMaintenanceRepository.findByIdAndAuthorizedStatus(request.getId(),
							ApplicationConstants.AUTH_STATUS);

				} catch (Exception ex1) {
					logger.error("Exception in findByIdAndAuthorizedStatus()", ex1);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Unable to fetch the Biller, please contact team...!\"}",
							HttpStatus.BAD_REQUEST);
				}

				billerData.setAuthorizedBy(request.getUserId());
				billerData.setAuthorizedDate(new Date());
				billerData.setAuthorizedStatus(request.getAuthorizedStatus());

				if (authStatusRowPresent == null) {
					try {
						billerMaintenanceRepository.save(billerData);
						try {
							HttpHeaders headers = new HttpHeaders();
							headers.set("Content-Type", "application/json");
							HttpEntity<String> scedulerRequest = new HttpEntity<>("", headers);
							ResponseEntity<String> respObj = restTemplate.exchange(schedulerUrl, HttpMethod.GET, scedulerRequest, String.class);
							logger.info("Scheduler Jobs refreshed successfully..!");
							resp = new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Biller authorized successfully..!\"}", new HttpHeaders(), HttpStatus.OK);
						} catch (Exception e) {
							e.printStackTrace();
							logger.error("Error triggering scheduled jobs..!" + e.getMessage());
							return new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Biller authorized successfully..!\"}",new HttpHeaders(), HttpStatus.OK);
						}
					} catch (Exception ex4) {
						logger.error("Unable to save user", ex4);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"Biller failed to save..!\"}", new HttpHeaders(),
								HttpStatus.BAD_REQUEST);

					}
				} else {
					TransactionStatus transactionStatus = null;
					try {
						DefaultTransactionDefinition def = new DefaultTransactionDefinition();
						def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
						transactionStatus = transactionManager.getTransaction(def);

						BillerHistoryEntity billerHis = new BillerHistoryEntity();
						billerHis.setId(authStatusRowPresent.getId());
						billerHis.setBillerName(authStatusRowPresent.getBillerName());
						billerHis.setBillerDesc(authStatusRowPresent.getBillerDesc());
						billerHis.setBillerMoreDetails(authStatusRowPresent.getBillerMoreDetails());
						billerHis.setValidationOperationId(authStatusRowPresent.getValidationOperationId());
						billerHis.setValidationServiceId(authStatusRowPresent.getValidationServiceId());
						billerHis.setNotificationServiceId(authStatusRowPresent.getNotificationServiceId());
						billerHis.setNotificationOperationId(authStatusRowPresent.getNotificationOperationId());
						billerHis.setNotificationRequiredFlag(authStatusRowPresent.getNotificationRequiredFlag());
						billerHis.setEnableNotifications(authStatusRowPresent.getEnableNotifications());
						billerHis.setFlexcubeDbViewName(authStatusRowPresent.getFlexcubeDbViewName());
						billerHis.setNotificationType(authStatusRowPresent.getNotificationType());
						billerHis.setFileTypeFormat(authStatusRowPresent.getFileTypeFormat());
						billerHis.setDownloadReceiptsServiceId(authStatusRowPresent.getDownloadReceiptsServiceId());
						billerHis.setDownloadReceiptsOperationId(authStatusRowPresent.getDownloadReceiptsOperationId());
						billerHis.setTransferType(authStatusRowPresent.getTransferType());
						billerHis.setModifiedBy(authStatusRowPresent.getModifiedBy());
						billerHis.setUpdatedDate(authStatusRowPresent.getUpdatedDate());
						billerHis.setUpdatedDate(new Date());
						billerHis.setAuthorizedBy(authStatusRowPresent.getAuthorizedBy());
						billerHis.setAuthorizedDate(authStatusRowPresent.getAuthorizedDate());
						billerHis.setAuthorizedStatus(authStatusRowPresent.getAuthorizedStatus());
						billerHis.setVersionNo(authStatusRowPresent.getVersionNo());
						billerHis.setCreatedBy(authStatusRowPresent.getCreatedBy());
						billerHis.setCreatedDate(authStatusRowPresent.getCreatedDate());
						billerHis.setOperation(authStatusRowPresent.getOperation());
						billerHis.setModifiedBy(billerData.getModifiedBy());
						billerHis.setUpdatedDate(billerData.getUpdatedDate());
						billerHis.setSchedulerTimeDetails(billerData.getSchedulerTimeDetails());
						billerHis.setDownloadRecptCronExpn(billerData.getDownloadRecptCronExpn());
						billerHis.setSendNotificationsCronExpn(billerData.getSendNotificationsCronExpn());
						billerHis.setActiveStatus(billerData.getActiveStatus());
						billerMaintenanceRepository.save(billerData);
						cacheClearTask.removeBillersFromCache();

						billerMaintenanceRepository.deleteByIdAndVersionNoAndAuthorizedStatus(
								authStatusRowPresent.getId(), authStatusRowPresent.getVersionNo(),
								ApplicationConstants.AUTH_STATUS);

						if (billerData.getOperation().equalsIgnoreCase("D")) {
							billerMaintenanceRepository.deleteByIdAndVersionNoAndAuthorizedStatus(
									authStatusRowPresent.getId(), authStatusRowPresent.getVersionNo() + 1,
									ApplicationConstants.AUTH_STATUS);
						}

						try {
							historyRepo.save(billerHis);
						} catch (Exception e) {
							e.printStackTrace();
							return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"failed to authorize Biller..!\"}", new HttpHeaders(), HttpStatus.BAD_REQUEST);
						}
						transactionManager.commit(transactionStatus);
						
						try {
							HttpHeaders headers = new HttpHeaders();
							headers.set("Content-Type", "application/json");
							HttpEntity<String> scedulerRequest = new HttpEntity<>("", headers);
							ResponseEntity<String> respObj = restTemplate.exchange(schedulerUrl, HttpMethod.GET, scedulerRequest, String.class);
							logger.info("Scheduler Jobs refreshed successfully..!");
							resp = new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Biller authorized successfully..!\"}", new HttpHeaders(), HttpStatus.OK);
						} catch (Exception e) {
							e.printStackTrace();
							logger.error("Error triggering scheduled jobs..!" + e.getMessage());
							return new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Biller authorized successfully..!\"}", new HttpHeaders(), HttpStatus.OK);
						}
						
						return new ResponseEntity<Object>( "{\"status\": \"success\",\"message\":\"Biller authorized successfull..!\"}", new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex2) {
						if (transactionStatus != null) {
							transactionManager.rollback(transactionStatus);
						}
						logger.error("Unable to save holiday", ex2);
						resp = new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Biller authorized Successfully..!\"}", HttpStatus.OK);

					}
				}
			}
		} else {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Biller not found..!\"}", HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

	public BillerMaintenanceEntity findById(Long id, int versionNo) {
		return billerMaintenanceRepository.findByIdAndVersionNo(id, versionNo);
	}

	public void exportBillerExcel(HttpServletResponse response) {
		logger.info("*****BillerService.exportBillerExcel*****");
		List<Object[]> loginUsers = billerMaintenanceRepository.getAllBillerData();
		response.setContentType("application/vnd.ms-excel");
		response.setHeader("Content-Disposition", "attachment; filename=Biller_Report.xlsx");
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			XSSFSheet sheet = workbook.createSheet("Biller Report");
			CellStyle dateCellStyle = workbook.createCellStyle();
			CreationHelper createHelper = workbook.getCreationHelper();
			dateCellStyle.setDataFormat(createHelper.createDataFormat().getFormat("dd-MM-yyyy hh:mm:ss"));

			XSSFCellStyle borderCellStyle = workbook.createCellStyle();
			borderCellStyle.setBorderTop(BorderStyle.THIN);
			borderCellStyle.setBorderBottom(BorderStyle.THIN);
			borderCellStyle.setBorderLeft(BorderStyle.THIN);
			borderCellStyle.setBorderRight(BorderStyle.THIN);

			borderCellStyle.setTopBorderColor(IndexedColors.BLACK.getIndex());
			borderCellStyle.setBottomBorderColor(IndexedColors.BLACK.getIndex());
			borderCellStyle.setLeftBorderColor(IndexedColors.BLACK.getIndex());
			borderCellStyle.setRightBorderColor(IndexedColors.BLACK.getIndex());

			XSSFFont boldFont = workbook.createFont();
			boldFont.setBold(true);
			XSSFCellStyle headerStyle = workbook.createCellStyle();
			headerStyle.setFont(boldFont);
			
			int rowNumber = 0;
			XSSFRow headerRow = sheet.createRow(rowNumber++);
			headerRow.createCell(0).setCellValue("Si No.");
			headerRow.createCell(1).setCellValue("Biller ID");
			headerRow.createCell(2).setCellValue("Biller Name");
			headerRow.createCell(3).setCellValue("Biller Desc");
			headerRow.createCell(4).setCellValue("Biller More Details");
			headerRow.createCell(5).setCellValue("Validation ServiceId");
			headerRow.createCell(6).setCellValue("Validation OperationId");
			headerRow.createCell(7).setCellValue("Notification ServiceId");
			headerRow.createCell(8).setCellValue("Notification OperationId");
			headerRow.createCell(9).setCellValue("Notification Requried Flag");
			headerRow.createCell(10).setCellValue("Flexcube Db View Name");
			headerRow.createCell(11).setCellValue("Notification Type");
			headerRow.createCell(12).setCellValue("File Type Format");
			headerRow.createCell(13).setCellValue("Created By");
			headerRow.createCell(14).setCellValue("Created Date");
			headerRow.createCell(15).setCellValue("Modified By");
			headerRow.createCell(16).setCellValue("Updated Date");
			headerRow.createCell(17).setCellValue("Download Receipts ServiceId");
			headerRow.createCell(18).setCellValue("Download Receipts OperationId");
			headerRow.createCell(19).setCellValue("Trnsfer Type");
			headerRow.createCell(20).setCellValue("Authorized By");
			headerRow.createCell(21).setCellValue("Authorized Date");
			headerRow.createCell(22).setCellValue("Authorized Status");
			headerRow.createCell(23).setCellValue("Version No");
			headerRow.createCell(24).setCellValue("Enable Notifications");

			sheet.setColumnWidth(0, 5 * 256);
			sheet.setColumnWidth(1, 5 * 256);

			for (int i = 0; i < headerRow.getLastCellNum(); i++) {
				headerRow.getCell(i).setCellStyle(headerStyle);
			}
			for (Object[] loginUser : loginUsers) {
				XSSFRow dataRow = sheet.createRow(rowNumber++);
				dataRow.createCell(0).setCellValue(rowNumber - 1);
				dataRow.createCell(1).setCellValue(loginUser[0] != null ? loginUser[0].toString() : "");
				dataRow.createCell(2).setCellValue(loginUser[1] != null ? loginUser[1].toString() : "");
				dataRow.createCell(3).setCellValue(loginUser[2] != null ? loginUser[2].toString() : "");
				dataRow.createCell(4).setCellValue(loginUser[3] != null ? loginUser[3].toString() : "");
				dataRow.createCell(5).setCellValue(loginUser[4] != null ? loginUser[4].toString() : "");
				dataRow.createCell(6).setCellValue(loginUser[5] != null ? loginUser[5].toString() : "");
				dataRow.createCell(7).setCellValue(loginUser[6] != null ? loginUser[6].toString() : "");
				dataRow.createCell(8).setCellValue(loginUser[7] != null ? loginUser[7].toString() : "");
				dataRow.createCell(9).setCellValue(loginUser[8] != null ? loginUser[8].toString() : "");
				dataRow.createCell(10).setCellValue(loginUser[9] != null ? loginUser[9].toString() : "");
				dataRow.createCell(11).setCellValue(loginUser[10] != null ? loginUser[10].toString() : "");
				dataRow.createCell(12).setCellValue(loginUser[11] != null ? loginUser[11].toString() : "");
				dataRow.createCell(13).setCellValue(loginUser[24] != null ? loginUser[24].toString() : "");
				dataRow.createCell(14).setCellValue(loginUser[13] != null ? loginUser[13].toString() : "");
				dataRow.getCell(14).setCellStyle(dateCellStyle);
				dataRow.createCell(15).setCellValue(loginUser[25] != null ? loginUser[25].toString() : "");
				dataRow.createCell(16).setCellValue(loginUser[15] != null ? loginUser[15].toString() : "");
				dataRow.getCell(16).setCellStyle(dateCellStyle);
				dataRow.createCell(17).setCellValue(loginUser[16] != null ? loginUser[16].toString() : "");
				dataRow.createCell(18).setCellValue(loginUser[17] != null ? loginUser[17].toString() : "");
				dataRow.createCell(19).setCellValue(loginUser[18] != null ? loginUser[18].toString() : "");
				dataRow.createCell(20).setCellValue(loginUser[26] != null ? loginUser[26].toString() : "");
				dataRow.createCell(21).setCellValue(loginUser[20] != null ? loginUser[20].toString() : "");
				dataRow.getCell(21).setCellStyle(dateCellStyle);
				dataRow.createCell(22).setCellValue(loginUser[21] != null ? loginUser[21].toString() : "");
				dataRow.createCell(23).setCellValue(loginUser[22] != null ? loginUser[22].toString() : "");
				dataRow.createCell(24).setCellValue(loginUser[23] != null ? loginUser[23].toString() : "");

				int widthUnits = 10 * 256;
				dataRow.getSheet().setColumnWidth(dataRow.getLastCellNum(), widthUnits);

				for (int i = 0; i < dataRow.getLastCellNum(); i++) {
					dataRow.getCell(i).setCellStyle(borderCellStyle);
				}
			}
			workbook.write(response.getOutputStream());
		} catch (IOException e) {
			throw new RuntimeException("Unable to export Biller Maintenance  to Excel", e);
		}
	}
	
	private static String calculateScheduleTime (String param, String schedulerData) {
		String schedulerCron="";
		try {
		 	JSONParser parser = new JSONParser();
	        JSONObject schedulerDataJson = (JSONObject) parser.parse(schedulerData);
			
	  		if(schedulerDataJson.get(param)!=null && schedulerDataJson.get(param).toString().length()>0) {
	  			JSONObject jsonObject = (JSONObject) parser.parse(schedulerDataJson.get(param).toString());
				String seconds="*", hours="*", minutes="*";
				if(jsonObject.get("seconds")!=null && jsonObject.get("seconds").toString().length()>0) {
		  			seconds  =  jsonObject.get("seconds").toString();
		  		}
				if(jsonObject.get("minutes")!=null && jsonObject.get("minutes").toString().length()>0) {
		  			minutes  =  jsonObject.get("minutes").toString();
		  		}
				if(jsonObject.get("hours")!=null && jsonObject.get("hours").toString().length()>0) {
		  			hours  =  jsonObject.get("hours").toString();
		  		}
				schedulerCron = " "+seconds+" "+minutes+" "+hours+" * * *";
				//System.out.println("SchedulerCron ==  "+schedulerCron);
	  		}
		} catch (ParseException e) {
			if(schedulerCron == null || schedulerCron=="") {
				schedulerCron="0 0/01 * * * ?";
			}
		}
		return schedulerCron;
	}
	
	public ResponseEntity<Object> updateActiveStatus(BillerMaintenanceStatusRequest request) {
		ResponseEntity<Object> resp = null;
		BillerMaintenanceEntity billerEntity = null;
		try {
			billerEntity = billerMaintenanceRepository.findByIdAndVersionNoAndAuthorizedStatus(request.getId(),request.getVersionNo(), ApplicationConstants.AUTH_STATUS);
			if (billerEntity != null) {
				if (billerEntity.getActiveStatus() != null && ApplicationConstants.DISABLED.equalsIgnoreCase(billerEntity.getActiveStatus())) {
					billerMaintenanceRepository.modifyActiveStatus(billerEntity.getId(), billerEntity.getVersionNo(), ApplicationConstants.AUTH_STATUS, ApplicationConstants.ENABLED);
					resp = new ResponseEntity<>("{\"status\": \"success\",\"message\":\"Active status updated successfully...!\"}",	HttpStatus.OK);
				} else if (billerEntity.getActiveStatus() != null && ApplicationConstants.ENABLED.equalsIgnoreCase(billerEntity.getActiveStatus())) {
					billerMaintenanceRepository.modifyActiveStatus(billerEntity.getId(), billerEntity.getVersionNo(), ApplicationConstants.AUTH_STATUS, ApplicationConstants.DISABLED);
					resp = new ResponseEntity<>( "{\"status\": \"success\",\"message\":\"Active status updated successfully...!\"}", HttpStatus.OK);
				}
				cacheClearTask.removeBillersFromCache();
			} else {
				resp = new ResponseEntity<>("{\"status\": \"fail\",\"message\":\"Biller not found..!\"}", HttpStatus.BAD_REQUEST);
			}

		} catch (Exception e) {
			logger.error("Error updating active status: " + e.getMessage());
			resp = new ResponseEntity<>("{\"status\": \"fail\",\"message\":\"Failed to update active status..!\"}",	HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

}
