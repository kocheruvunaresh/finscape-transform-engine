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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.finscape.configurator.cache.CacheClearTask;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.utils.ApplicationConstants;
import com.finscape.commonlib.dto.TransferTypeDTO;
import com.finscape.commonlib.model.TransferTypeEntity;
import com.finscape.commonlib.model.TransferTypeHistoryEntity;
import com.finscape.commonlib.repository.TransferTypeHistoryRepository;
import com.finscape.commonlib.repository.TransferTypeRepository;
import com.finscape.commonlib.repository.TransferTypeSpecification;
import com.finscape.commonlib.request.TransferTypeRequest;
import com.finscape.commonlib.request.TransferTypeSearch;
import com.finscape.commonlib.request.TransferTypeStatusRequest;

@Service
public class TransferTypeService {

	static Logger logger = LoggerFactory.getLogger(TransferTypeService.class);

	@Autowired
	TransferTypeRepository paymentRepository;

	@Autowired
	TransferTypeHistoryRepository trnasferHistoryRepo;

	@Autowired
	PlatformTransactionManager transactionManager;

	@Autowired
	CacheClearTask cacheClearTask;

	public ResponseEntity<Object> addPayment(TransferTypeRequest paymentRequest) {
		ResponseEntity<Object> response = null;
		Integer lastId = null;
		TransferTypeEntity findByTransactionType = paymentRepository.findByTransactionType(paymentRequest.getTransactionType());
		if (findByTransactionType == null) {
			try {
				lastId = (paymentRepository.getNextId() == null ? 0 : paymentRepository.getNextId()) + 1;
			} catch (Exception ex) {
				logger.error("Unable to fetch user getNextId :", ex);
				List<String> errors = new ArrayList<>();
				errors.add(ex.getMessage());
				response = new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Unable to generate the id.\"}", HttpStatus.BAD_REQUEST);
			}
			try {
				TransferTypeEntity payment = new TransferTypeEntity();
				payment.setId(lastId);
				payment.setTransactionType(paymentRequest.getTransactionType());
				payment.setTransactionTypeDesc(paymentRequest.getTransactionTypeDesc());
				payment.setPrefix(paymentRequest.getPrefix());
				payment.setPrefix2(paymentRequest.getPrefix2());
				payment.setUri(paymentRequest.getUri());
				payment.setUri2(paymentRequest.getUri2());
				payment.setPrefixFlagRequired(paymentRequest.getPrefixFlagRequired());
				payment.setPrefixValue(paymentRequest.getPrefixValue());
				payment.setAdditionalFields(paymentRequest.getAdditionalFields());
				payment.setApiServiceId(paymentRequest.getApiServiceId());
				payment.setApiOperationId(paymentRequest.getApiOperationId());
				payment.setCdataFlag(paymentRequest.getCdataFlag());
				payment.setCreatedBy(paymentRequest.getUserId());
				payment.setCreatedDate(new Date());
				payment.setVersionNo(1);
				payment.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				payment.setActiveStatus(ApplicationConstants.ENABLED);
				
				cacheClearTask.removeTransferTypeFromCache();

				paymentRepository.save(payment);
			} catch (Exception e) {
				response = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Fail to add Transfer Type.\"}", new HttpHeaders(),
						HttpStatus.BAD_REQUEST);
			}
			response = new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Transfer Type is added successfully.\"}", new HttpHeaders(),
					HttpStatus.OK);
		} else {
			response = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Transfer Type is already exists...!\"}", new HttpHeaders(),
					HttpStatus.BAD_REQUEST);
		}

		return response;
	}

	public Map<String, Object> findPaginated(TransferTypeSearch paymentSearch, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		TransferTypeSpecification spec = new TransferTypeSpecification(paymentSearch);
		Page<TransferTypeEntity> pageResult = null;
		Page<TransferTypeDTO> dtos;
		Map<String, Object> response = new HashMap<>();

		try {
			pageResult = paymentRepository.findAll(spec, paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, TransferTypeDTO.class));

			response.put("propertyDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;
	}

	public ResponseEntity<Object> updatePayment(TransferTypeRequest request) {
		logger.info("In TransferTypeService.updateUserDetails()");
		ResponseEntity<Object> resp = null;
		List<TransferTypeEntity> transferEntity = null;
		try {
			transferEntity = paymentRepository.findById(request.getId());
		} catch (Exception ex) {
			logger.info("Exception in TransferTypeService(getById()");
			resp = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Failed to update the Transfer Type...!\"}",
					HttpStatus.BAD_REQUEST);
		}

		TransferTypeEntity newDublicate = new TransferTypeEntity();
		for (TransferTypeEntity trnsferEntity : transferEntity) {
			if (trnsferEntity.getVersionNo() == request.getVersionNo()) {
				newDublicate.setId(trnsferEntity.getId());
				newDublicate.setTransactionType(request.getTransactionType());
				newDublicate.setTransactionTypeDesc(request.getTransactionTypeDesc());
				newDublicate.setPrefix(request.getPrefix());
				newDublicate.setPrefix2(request.getPrefix2());
				newDublicate.setUri(request.getUri());
				newDublicate.setUri2(request.getUri2());
				newDublicate.setPrefixFlagRequired(request.getPrefixFlagRequired());
				newDublicate.setPrefixValue(request.getPrefixValue());
				newDublicate.setAdditionalFields(request.getAdditionalFields());
				newDublicate.setApiServiceId(request.getApiServiceId());
				newDublicate.setApiOperationId(request.getApiOperationId());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(trnsferEntity.getAuthorizedBy());
				newDublicate.setCdataFlag(trnsferEntity.getCdataFlag());
				newDublicate.setAuthorizedDate(trnsferEntity.getAuthorizedDate());
				newDublicate.setAuthorizedStatus(trnsferEntity.getAuthorizedStatus());
				newDublicate.setVersionNo(trnsferEntity.getVersionNo());
				newDublicate.setCreatedBy(trnsferEntity.getCreatedBy());
				newDublicate.setCreatedDate(trnsferEntity.getCreatedDate());
				newDublicate.setActiveStatus(trnsferEntity.getActiveStatus());
			}
		}

		if (transferEntity.size() == 1) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {

				newDublicate.setId(request.getId());
				newDublicate.setTransactionType(request.getTransactionType());
				newDublicate.setTransactionTypeDesc(request.getTransactionTypeDesc());
				newDublicate.setPrefix(request.getPrefix());
				newDublicate.setPrefix2(request.getPrefix2());
				newDublicate.setUri(request.getUri());
				newDublicate.setUri2(request.getUri2());
				newDublicate.setPrefixFlagRequired(request.getPrefixFlagRequired());
				newDublicate.setPrefixValue(request.getPrefixValue());
				newDublicate.setCdataFlag(request.getCdataFlag());
				newDublicate.setAdditionalFields(request.getAdditionalFields());
				newDublicate.setApiServiceId(request.getApiServiceId());
				newDublicate.setApiOperationId(request.getApiOperationId());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setVersionNo(newDublicate.getVersionNo());
				newDublicate.setActiveStatus(newDublicate.getActiveStatus());

				try {
					paymentRepository.save(newDublicate);
					return new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Transfer Type updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex6) {
					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Transfer Type...!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);
				}

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.REJECT_STATUS)) {
				newDublicate.setTransactionType(request.getTransactionType());
				newDublicate.setTransactionTypeDesc(request.getTransactionTypeDesc());
				newDublicate.setPrefix(request.getPrefix());
				newDublicate.setPrefix2(request.getPrefix2());
				newDublicate.setUri(request.getUri());
				newDublicate.setUri2(request.getUri2());
				newDublicate.setPrefixFlagRequired(request.getPrefixFlagRequired());
				newDublicate.setPrefixValue(request.getPrefixValue());
				newDublicate.setAdditionalFields(request.getAdditionalFields());
				newDublicate.setApiServiceId(request.getApiServiceId());
				newDublicate.setCdataFlag(request.getCdataFlag());
				newDublicate.setApiOperationId(request.getApiOperationId());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setActiveStatus(newDublicate.getActiveStatus());

				try {
					cacheClearTask.removeTransferTypeFromCache();

					paymentRepository.save(newDublicate);
					resp = new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Transfer Type updated successfull...!\"}", new HttpHeaders(), HttpStatus.OK);
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Transfer Type...!\"}",
							HttpStatus.BAD_REQUEST);
				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				newDublicate.setTransactionType(request.getTransactionType());
				newDublicate.setTransactionTypeDesc(request.getTransactionTypeDesc());
				newDublicate.setPrefix(request.getPrefix());
				newDublicate.setPrefix2(request.getPrefix2());
				newDublicate.setUri(request.getUri());
				newDublicate.setUri2(request.getUri2());
				newDublicate.setPrefixFlagRequired(request.getPrefixFlagRequired());
				newDublicate.setPrefixValue(request.getPrefixValue());
				newDublicate.setAdditionalFields(request.getAdditionalFields());
				newDublicate.setApiServiceId(request.getApiServiceId());
				newDublicate.setApiOperationId(request.getApiOperationId());
				newDublicate.setCdataFlag(request.getCdataFlag());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setCreatedBy(request.getUserId());
				newDublicate.setCreatedDate(new Date());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setVersionNo(request.getVersionNo() + 1);
				newDublicate.setOperation(request.getOperation());
				newDublicate.setActiveStatus(newDublicate.getActiveStatus());

				try {
					cacheClearTask.removeTransferTypeFromCache();
					paymentRepository.save(newDublicate);
					if(request.getOperation().equalsIgnoreCase("D")) {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Transfer Type Delete operation Intiated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
						}else {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Transfer Type updated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
						}
				} catch (Exception ex1) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Transfer Type......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			}

		} else if (transferEntity.size() == 2) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"This version Transfer Type cannot be modified, as the updated version is pending for authorization.......!\"}",
						HttpStatus.BAD_REQUEST);

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
				newDublicate.setTransactionType(request.getTransactionType());
				newDublicate.setTransactionTypeDesc(request.getTransactionTypeDesc());
				newDublicate.setPrefix(request.getPrefix());
				newDublicate.setPrefix2(request.getPrefix2());
				newDublicate.setUri(request.getUri());
				newDublicate.setUri2(request.getUri2());
				newDublicate.setPrefixFlagRequired(request.getPrefixFlagRequired());
				newDublicate.setPrefixValue(request.getPrefixValue());
				newDublicate.setAdditionalFields(request.getAdditionalFields());
				newDublicate.setCdataFlag(request.getCdataFlag());
				newDublicate.setApiServiceId(request.getApiServiceId());
				newDublicate.setApiOperationId(request.getApiOperationId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setActiveStatus(newDublicate.getActiveStatus());

				try {
					cacheClearTask.removeTransferTypeFromCache();
					paymentRepository.save(newDublicate);

					return new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Transfer Type modified successfull..!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex3) {

					return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"This operation could not be completed as an error occurred, while saving user details in the database!..!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}
			}
		} else {
			return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Transfer Type and version not found...!\"}", new HttpHeaders(),
					HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

	public void deleteProperty(int id, int versionNo) throws RecordNotFoundException {
		TransferTypeEntity trnsferData = null;
		try {
			trnsferData = paymentRepository.findByIdAndVersionNo(id, versionNo);
		} catch (Exception e) {
			e.printStackTrace();
		}
		if (trnsferData == null) {
			throw new RecordNotFoundException("No record found : " + id);
		} else {
			try {
				TransferTypeHistoryEntity trnsferHistoryEntity = new TransferTypeHistoryEntity();
				trnsferHistoryEntity.setId(trnsferData.getId());
				trnsferHistoryEntity.setTransactionType(trnsferData.getTransactionType());
				trnsferHistoryEntity.setTransactionTypeDesc(trnsferData.getTransactionTypeDesc());
				trnsferHistoryEntity.setPrefix(trnsferData.getPrefix());
				trnsferHistoryEntity.setPrefix2(trnsferData.getPrefix2());
				trnsferHistoryEntity.setUri(trnsferData.getUri());
				trnsferHistoryEntity.setUri2(trnsferData.getUri2());
				trnsferHistoryEntity.setPrefixFlagRequired(trnsferData.getPrefixFlagRequired());
				trnsferHistoryEntity.setPrefixValue(trnsferData.getPrefixValue());
				trnsferHistoryEntity.setAdditionalFields(trnsferData.getAdditionalFields());
				trnsferHistoryEntity.setApiServiceId(trnsferData.getApiServiceId());
				trnsferHistoryEntity.setApiOperationId(trnsferData.getApiOperationId());
				trnsferHistoryEntity.setCdataFlag(trnsferData.getCdataFlag());
				trnsferHistoryEntity.setModifiedBy(trnsferData.getModifiedBy());
				trnsferHistoryEntity.setUpdatedDate(trnsferData.getUpdatedDate());
				trnsferHistoryEntity.setUpdatedDate(trnsferData.getUpdatedDate());
				trnsferHistoryEntity.setAuthorizedBy(trnsferData.getAuthorizedBy());
				trnsferHistoryEntity.setAuthorizedDate(trnsferData.getAuthorizedDate());
				trnsferHistoryEntity.setAuthorizedStatus(trnsferData.getAuthorizedStatus());
				trnsferHistoryEntity.setVersionNo(trnsferData.getVersionNo());
				trnsferHistoryEntity.setCreatedBy(trnsferData.getCreatedBy());
				trnsferHistoryEntity.setCreatedDate(trnsferData.getCreatedDate());
				trnasferHistoryRepo.save(trnsferHistoryEntity);
				cacheClearTask.removeTransferTypeFromCache();
				paymentRepository.deleteByIdAndVersionNo(id, versionNo);

			} catch (Exception e) {

				e.printStackTrace();
				throw new RecordNotFoundException("Record not deleted" + id);
			}
		}

	}

	public ResponseEntity<Object> authorizePayment(TransferTypeRequest request) {
		logger.info("*****TransferTypeService.authorizePayment*****");
		ResponseEntity<Object> resp = null;
		TransferTypeEntity transferlist = null;
		TransferTypeEntity authStatusRowPresent = null;

		try {
			transferlist = paymentRepository.findByIdAndVersionNo(request.getId(), request.getVersionNo());

			if (transferlist == null) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"success\",\"message\":\"TransferType not found matching with this version No..!\"}",
						HttpStatus.BAD_REQUEST);

			}
		} catch (Exception ex) {
			logger.error("Exception in findByIdAndVersionNo()", ex);

			resp = new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Unable to fetch the details..!\"}", HttpStatus.BAD_REQUEST);
		}

		if (transferlist != null) {
			if (request.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {

				try {
					transferlist.setAuthorizedBy(request.getUserId());
					transferlist.setAuthorizedDate(new Date());
					transferlist.setAuthorizedStatus(request.getAuthorizedStatus());

					paymentRepository.save(transferlist);

					TransferTypeHistoryEntity transferHistoryEntity = new TransferTypeHistoryEntity();
					transferHistoryEntity.setId(transferlist.getId());
					transferHistoryEntity.setTransactionType(transferlist.getTransactionType());
					transferHistoryEntity.setTransactionTypeDesc(transferlist.getTransactionTypeDesc());
					transferHistoryEntity.setPrefix(transferlist.getPrefix());
					transferHistoryEntity.setPrefix2(transferlist.getPrefix2());
					transferHistoryEntity.setUri(transferlist.getUri());
					transferHistoryEntity.setUri2(transferlist.getUri2());
					transferHistoryEntity.setPrefixFlagRequired(transferlist.getPrefixFlagRequired());
					transferHistoryEntity.setPrefixValue(transferlist.getPrefixValue());
					transferHistoryEntity.setAdditionalFields(transferlist.getAdditionalFields());
					transferHistoryEntity.setApiServiceId(transferlist.getApiServiceId());
					transferHistoryEntity.setApiOperationId(transferlist.getApiOperationId());
					transferHistoryEntity.setCdataFlag(transferlist.getCdataFlag());
					transferHistoryEntity.setModifiedBy(transferlist.getModifiedBy());
					transferHistoryEntity.setUpdatedDate(transferlist.getUpdatedDate());
					transferHistoryEntity.setUpdatedDate(new Date());
					transferHistoryEntity.setAuthorizedBy(transferlist.getAuthorizedBy());
					transferHistoryEntity.setAuthorizedDate(transferlist.getAuthorizedDate());
					transferHistoryEntity.setAuthorizedStatus(transferlist.getAuthorizedStatus());
					transferHistoryEntity.setVersionNo(transferlist.getVersionNo());
					transferHistoryEntity.setCreatedBy(transferlist.getCreatedBy());
					transferHistoryEntity.setCreatedDate(transferlist.getCreatedDate());
					transferHistoryEntity.setOperation(transferlist.getOperation());
					transferHistoryEntity.setActiveStatus(transferlist.getActiveStatus());

					trnasferHistoryRepo.save(transferHistoryEntity);

					paymentRepository.deleteByIdAndVersionNoAndAuthorizedStatus(request.getId(), request.getVersionNo(),
							ApplicationConstants.REJECT_STATUS);

					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"TransferType rejected successfully...!\"}",
							HttpStatus.OK);

				} catch (Exception e) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"TransferType rejected failed...!\"}",
							HttpStatus.BAD_REQUEST);

				}
			} else if (transferlist.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {

				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"TransferType already authorized.!\"}", new HttpHeaders(),
						HttpStatus.BAD_REQUEST);
			} else {
				try {
					authStatusRowPresent = paymentRepository.findByIdAndAuthorizedStatus(request.getId(),
							ApplicationConstants.AUTH_STATUS);

				} catch (Exception ex1) {
					logger.error("Exception in findByIdAndAuthorizedStatus()", ex1);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Unable to fetch the TransferType, please contact team...!\"}",
							HttpStatus.BAD_REQUEST);
				}

				transferlist.setAuthorizedBy(request.getUserId());
				transferlist.setAuthorizedDate(new Date());
				transferlist.setAuthorizedStatus(request.getAuthorizedStatus());

				if (authStatusRowPresent == null) {
					try {
						paymentRepository.save(transferlist);

						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"TransferType authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex4) {
						logger.error("Unable to save user", ex4);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"TransferType failed to save..!\"}",
								new HttpHeaders(), HttpStatus.BAD_REQUEST);

					}
				} else {
					TransactionStatus transactionStatus = null;
					try {
						DefaultTransactionDefinition def = new DefaultTransactionDefinition();
						def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
						transactionStatus = transactionManager.getTransaction(def);

						TransferTypeHistoryEntity trnsferHistoryEntity = new TransferTypeHistoryEntity();
						trnsferHistoryEntity.setId(authStatusRowPresent.getId());
						trnsferHistoryEntity.setTransactionType(authStatusRowPresent.getTransactionType());
						trnsferHistoryEntity.setTransactionTypeDesc(authStatusRowPresent.getTransactionTypeDesc());
						trnsferHistoryEntity.setPrefix(authStatusRowPresent.getPrefix());
						trnsferHistoryEntity.setPrefix2(authStatusRowPresent.getPrefix2());
						trnsferHistoryEntity.setUri(authStatusRowPresent.getUri());
						trnsferHistoryEntity.setUri2(authStatusRowPresent.getUri2());
						trnsferHistoryEntity.setPrefixFlagRequired(authStatusRowPresent.getPrefixFlagRequired());
						trnsferHistoryEntity.setPrefixValue(authStatusRowPresent.getPrefixValue());
						trnsferHistoryEntity.setAdditionalFields(authStatusRowPresent.getAdditionalFields());
						trnsferHistoryEntity.setApiServiceId(authStatusRowPresent.getApiServiceId());
						trnsferHistoryEntity.setApiOperationId(authStatusRowPresent.getApiOperationId());
						trnsferHistoryEntity.setCdataFlag(authStatusRowPresent.getCdataFlag());
						trnsferHistoryEntity.setModifiedBy(authStatusRowPresent.getModifiedBy());
						trnsferHistoryEntity.setUpdatedDate(authStatusRowPresent.getUpdatedDate());
						trnsferHistoryEntity.setUpdatedDate(new Date());
						trnsferHistoryEntity.setAuthorizedBy(authStatusRowPresent.getAuthorizedBy());
						trnsferHistoryEntity.setAuthorizedDate(authStatusRowPresent.getAuthorizedDate());
						trnsferHistoryEntity.setAuthorizedStatus(authStatusRowPresent.getAuthorizedStatus());
						trnsferHistoryEntity.setVersionNo(authStatusRowPresent.getVersionNo());
						trnsferHistoryEntity.setCreatedBy(authStatusRowPresent.getCreatedBy());
						trnsferHistoryEntity.setCreatedDate(authStatusRowPresent.getCreatedDate());
						trnsferHistoryEntity.setOperation(authStatusRowPresent.getOperation());
						trnsferHistoryEntity.setActiveStatus(authStatusRowPresent.getActiveStatus());
						
						transferlist.setModifiedBy(transferlist.getModifiedBy());
						transferlist.setUpdatedDate(new Date());
						paymentRepository.save(transferlist);
						cacheClearTask.removeTransferTypeFromCache();

						paymentRepository.deleteByIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getId(),
								authStatusRowPresent.getVersionNo(), ApplicationConstants.AUTH_STATUS);

						if( "D".equals(transferlist.getOperation())) {
							paymentRepository.deleteByIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getId(),
									authStatusRowPresent.getVersionNo()+1, ApplicationConstants.AUTH_STATUS);
							}
						try {

							trnasferHistoryRepo.save(trnsferHistoryEntity);
						} catch (Exception e) {
							e.printStackTrace();
							return new ResponseEntity<Object>(
									"{\"status\": \"fail\",\"message\":\"failed to authorize TransferType..!\"}",
									new HttpHeaders(), HttpStatus.BAD_REQUEST);
						}
						transactionManager.commit(transactionStatus);
						return new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"TransferType authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex2) {
						if (transactionStatus != null) {
							transactionManager.rollback(transactionStatus);
						}
						logger.error("Unable to save holiday", ex2);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"TransferType authorized Successfully..!\"}",
								HttpStatus.OK);

					}
				}
			}
		} else {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"TransferType not found..!\"}",
					HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

	public TransferTypeEntity findById(int id, int versionNo) throws RecordNotFoundException {
		TransferTypeEntity userData = null;
		try {
			userData = paymentRepository.findByIdAndVersionNo(id, versionNo);
		} catch (Exception e) {
			e.printStackTrace();
		}
		if (userData == null) {
			throw new RecordNotFoundException("No record found : " + id);
		}
		return userData;
	}

	public void exportPaymentExcel(HttpServletResponse response) {
		logger.info("*****TransferTypeService.exportPaymentExcel*****");

		List<Object[]> loginUsers = paymentRepository.getAllPaymentData();

		response.setContentType("application/vnd.ms-excel");
		response.setHeader("Content-Disposition", "attachment; filename=Transaction_Report.xlsx");
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			XSSFSheet sheet = workbook.createSheet("Transaction Report");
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
			headerRow.createCell(1).setCellValue("Id");
			headerRow.createCell(2).setCellValue("Transaction Type");
			headerRow.createCell(3).setCellValue("Transaction Type Desc");
			headerRow.createCell(4).setCellValue("Additional Feilds");
			headerRow.createCell(5).setCellValue("Api OperationId");
			headerRow.createCell(6).setCellValue("Api ServiceId");
			headerRow.createCell(7).setCellValue("Prefix");
			headerRow.createCell(8).setCellValue("Prefix 2");
			headerRow.createCell(9).setCellValue("Prefix Flag Requried");
			headerRow.createCell(10).setCellValue("Prefix Value");
			headerRow.createCell(11).setCellValue("Uri");
			headerRow.createCell(12).setCellValue("Uri 2");
			headerRow.createCell(13).setCellValue("Created By");
			headerRow.createCell(14).setCellValue("Created Date");
			headerRow.createCell(15).setCellValue("Modified By");
			headerRow.createCell(16).setCellValue("Updated Date");
			headerRow.createCell(17).setCellValue("Version No");
			headerRow.createCell(18).setCellValue("Cdata Flag");
			headerRow.createCell(19).setCellValue("Authorized By");
			headerRow.createCell(20).setCellValue("Authorized Date");
			headerRow.createCell(21).setCellValue("Authorized Status");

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
				dataRow.createCell(13).setCellValue(loginUser[21] != null ? loginUser[21].toString() : "");
				dataRow.createCell(14).setCellValue(loginUser[13] != null ? loginUser[13].toString() : "");
				dataRow.getCell(14).setCellStyle(dateCellStyle);
				dataRow.createCell(15).setCellValue(loginUser[22] != null ? loginUser[22].toString() : "");
				dataRow.createCell(16).setCellValue(loginUser[15] != null ? loginUser[15].toString() : "");
				dataRow.getCell(16).setCellStyle(dateCellStyle);
				dataRow.createCell(17).setCellValue(loginUser[16] != null ? loginUser[16].toString() : "");
				dataRow.createCell(18).setCellValue(loginUser[17] != null ? loginUser[17].toString() : "");
				dataRow.createCell(19).setCellValue(loginUser[22] != null ? loginUser[22].toString() : "");
				dataRow.createCell(20).setCellValue(loginUser[19] != null ? loginUser[19].toString() : "");
				dataRow.getCell(20).setCellStyle(dateCellStyle);
				dataRow.createCell(21).setCellValue(loginUser[20] != null ? loginUser[20].toString() : "");

				int widthUnits = 10 * 256;
				dataRow.getSheet().setColumnWidth(dataRow.getLastCellNum(), widthUnits);

				for (int i = 0; i < dataRow.getLastCellNum(); i++) {
					dataRow.getCell(i).setCellStyle(borderCellStyle);
				}
			}
			workbook.write(response.getOutputStream());
		} catch (IOException e) {
			throw new RuntimeException("Unable to export Transaction Type Details to Excel", e);
		}
	}

	public ResponseEntity<Object> updateActiveStatus(TransferTypeStatusRequest request) {
		ResponseEntity<Object> resp = null;
		TransferTypeEntity TransferTypeEntity =null;
		try {
			 TransferTypeEntity = paymentRepository.findByIdAndVersionNoAndAuthorizedStatus(request.getId(), request.getVersionNo(), ApplicationConstants.AUTH_STATUS);
			if (TransferTypeEntity != null) {
				if (TransferTypeEntity.getActiveStatus() != null && ApplicationConstants.DISABLED.equalsIgnoreCase(TransferTypeEntity.getActiveStatus())) {
					paymentRepository.modifyActiveStatus(TransferTypeEntity.getId(), TransferTypeEntity.getVersionNo(), ApplicationConstants.AUTH_STATUS, ApplicationConstants.ENABLED);
					resp = new ResponseEntity<>("{\"status\": \"success\",\"message\":\"Active status updated successfully...!\"}",	HttpStatus.OK);
				} else if (TransferTypeEntity.getActiveStatus() != null && ApplicationConstants.ENABLED.equalsIgnoreCase(TransferTypeEntity.getActiveStatus())) {
					paymentRepository.modifyActiveStatus(TransferTypeEntity.getId(), TransferTypeEntity.getVersionNo(), ApplicationConstants.AUTH_STATUS, ApplicationConstants.DISABLED);
					resp = new ResponseEntity<>( "{\"status\": \"success\",\"message\":\"Active status updated successfully...!\"}", HttpStatus.OK);
				}
				cacheClearTask.removeTransferTypeFromCache();
			} else {
				resp = new ResponseEntity<>("{\"status\": \"fail\",\"message\":\"Transfer Type not found..!\"}", HttpStatus.BAD_REQUEST);
			}

		} catch (Exception e) {
			logger.error("Error updating active status: " + e.getMessage());
			resp = new ResponseEntity<>("{\"status\": \"fail\",\"message\":\"Failed to update active status..!\"}",	HttpStatus.BAD_REQUEST);
		}
		return resp;
	}
}
