package com.finscape.configurator.service;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import org.apache.commons.beanutils.BeanUtils;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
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
import com.finscape.commonlib.dto.BasicAuthDTO;
import com.finscape.commonlib.model.BasicAuthOperation;
import com.finscape.commonlib.model.BasicAuthUsersEntity;
import com.finscape.commonlib.model.BasicAuthUsersHistoryEntity;
import com.finscape.commonlib.repository.BasicAuthOperationRepository;
import com.finscape.commonlib.repository.BasicAuthSpecification;
import com.finscape.commonlib.repository.BasicAuthUsersHistoryRepository;
import com.finscape.commonlib.repository.BasicAuthUsersRepository;
import com.finscape.commonlib.request.BasicAuthOperationRequest;
import com.finscape.commonlib.request.BasicAuthRequest;
import com.finscape.commonlib.request.BasicAuthSearch;

@Service
public class BasicAuthService {

	static Logger logger = LoggerFactory.getLogger(BasicAuthService.class);

	@Autowired
	BasicAuthUsersRepository usersRepository;
	
	@Autowired
	BasicAuthOperationRepository operationRepository;

	@Autowired
	BasicAuthUsersHistoryRepository historyRepo;

	@Autowired
	BCryptPasswordEncoder bCryptPasswordEncoder;

	@Autowired
	CacheClearTask cacheClearTask;

	@Autowired
	PlatformTransactionManager transactionManager;

	public ResponseEntity<Object> addBasicAuth(BasicAuthRequest request) throws IllegalAccessException, InvocationTargetException {
		ResponseEntity<Object> response = null;
		Integer lastId = null;

		try {
			lastId = (usersRepository.getNextId() == null ? 0 : usersRepository.getNextId()) + 1;

		} catch (Exception ex) {
			logger.error("Unable to fetch user getNextId :", ex);
			List<String> errors = new ArrayList<>();
			errors.add(ex.getMessage());
			response = new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Unable to generate the id.\"}", HttpStatus.BAD_REQUEST);
		}

		BasicAuthUsersEntity findByUsername = usersRepository.findByUsername(request.getUsername());
		if (findByUsername == null) {
			BasicAuthUsersEntity user = new BasicAuthUsersEntity();
			user.setUserId(lastId);
			user.setUsername(request.getUsername());
			user.setPwd(new BCryptPasswordEncoder().encode(request.getRawPassword()));
			user.setDisabled(request.isDisabled());
			user.setRawPassword(request.getRawPassword());
			user.setUserdtls(request.getDescription());
			user.setEmailId(request.getEmailId());
			user.setMobileNo(request.getMobileNo());
			user.setIpWhitelistFlag(request.getIpWhitelistFlag());
			user.setAdminFlag(request.getAdminFlag());
			user.setCreatedBy(request.getId());
			user.setCreatedDate(new Date());
			user.setVersionNo(1);
			user.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
			for (BasicAuthOperationRequest childReq : request.getApiList()) {
				BasicAuthOperation entity = new BasicAuthOperation();
				BeanUtils.copyProperties(entity, childReq);
				entity.setBasicAuthUserId(user);
				entity.setCreatedBy(request.getId());
				entity.setCreatedDate(new Date());
				entity.setVersionNo(1);
				user.getApiList().add(entity);
			}
			cacheClearTask.removeBasicAuthDetailsFromCache();
			usersRepository.save(user);
			response = new ResponseEntity<Object>( "{\"status\": \"success\",\"message\":\"Basic auth credentials added successfully.\"}",  new HttpHeaders(), HttpStatus.OK);
		} else {
			response = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Basic auth credentials already exists...!\"}", new HttpHeaders(), HttpStatus.BAD_REQUEST);
		}
		return response;
	}

	public Map<String, Object> findPaginated(BasicAuthSearch userSearch, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		BasicAuthSpecification spec = new BasicAuthSpecification(userSearch);
		Page<BasicAuthUsersEntity> pageResult = null;
		Page<BasicAuthDTO> dtos;
		Map<String, Object> response = new HashMap<>();

		try {
//			pageResult = usersRepository.findAll(spec, paging);
            paging = PageRequest.of(paging.getPageNumber(), paging.getPageSize(),Sort.by(Sort.Order.desc("userId")));
            pageResult = usersRepository.findAllWithApiList(paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, BasicAuthDTO.class));
			response.put("userDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;

	}

	public ResponseEntity<Object> updateBasicAuth(BasicAuthRequest request) throws IllegalAccessException, InvocationTargetException {
		logger.info("In StaticPropertyService.updateProperty()");
		ResponseEntity<Object> resp = null;
		List<BasicAuthUsersEntity> basicAuthList = null;

		try {
			basicAuthList = usersRepository.findByUserId(request.getUserId());
		} catch (Exception ex) {
			logger.info("Exception in StaticPropertyService(getById()");
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Failed to update the Basic Auth...!\"}", HttpStatus.BAD_REQUEST);
		}

		BasicAuthUsersEntity newDublicate = new BasicAuthUsersEntity();
		for (BasicAuthUsersEntity userInfo : basicAuthList) {
			if (userInfo.getVersionNo() == request.getVersionNo()) {
				newDublicate.setUserId(userInfo.getUserId());
				newDublicate.setUsername(userInfo.getUsername());
				newDublicate.setPwd(userInfo.getPwd());
				newDublicate.setDisabled(userInfo.isDisabled());
				newDublicate.setRawPassword(userInfo.getRawPassword());
				newDublicate.setUserdtls(userInfo.getUserdtls());
				newDublicate.setEmailId(userInfo.getEmailId());
				newDublicate.setMobileNo(userInfo.getMobileNo());
				newDublicate.setIpWhitelistFlag(userInfo.getIpWhitelistFlag());
				newDublicate.setAdminFlag(userInfo.getAdminFlag());
				newDublicate.setModifiedBy(userInfo.getModifiedBy());
				newDublicate.setModifiedBy(request.getId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(userInfo.getAuthorizedBy());
				newDublicate.setAuthorizedDate(userInfo.getAuthorizedDate());
				newDublicate.setAuthorizedStatus(userInfo.getAuthorizedStatus());
				newDublicate.setVersionNo(userInfo.getVersionNo());
				newDublicate.setCreatedBy(userInfo.getCreatedBy());
				newDublicate.setCreatedDate(userInfo.getCreatedDate());
				//newDublicate.setApiList(userInfo.getApiList());
			}
		}

		if (basicAuthList.size() == 1) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {

				newDublicate.setUserId(request.getUserId());
				newDublicate.setUsername(request.getUsername());
				newDublicate.setPwd(new BCryptPasswordEncoder().encode(request.getRawPassword()));
				newDublicate.setDisabled(request.isDisabled());
				newDublicate.setRawPassword(request.getRawPassword());
				newDublicate.setEmailId(request.getEmailId());
				newDublicate.setMobileNo(request.getMobileNo());
				newDublicate.setUserdtls(request.getDescription());
				newDublicate.setIpWhitelistFlag(request.getIpWhitelistFlag());
				newDublicate.setAdminFlag( request.getAdminFlag() );
				newDublicate.setModifiedBy(request.getId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setVersionNo(newDublicate.getVersionNo());
				for (BasicAuthOperationRequest childReq : request.getApiList()) {
					BasicAuthOperation entity = new BasicAuthOperation();
					BeanUtils.copyProperties(entity, childReq);
					entity.setBasicAuthUserId(newDublicate);
					entity.setCreatedBy(request.getId());
					entity.setCreatedDate(new Date());
					entity.setVersionNo(newDublicate.getVersionNo());
					newDublicate.getApiList().add(entity);
				}
				try {
					usersRepository.save(newDublicate);
					return new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Basic Auth updated successfully...!\"}", new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex6) {
					return new ResponseEntity<Object>( "{\"status\": \"fail\",\"message\":\"Failed to update the Basic Auth details...!\"}", new HttpHeaders(), HttpStatus.BAD_REQUEST);
				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.REJECT_STATUS)) {
				newDublicate.setPwd(new BCryptPasswordEncoder().encode(request.getRawPassword()));
				newDublicate.setUsername( request.getUsername());
				newDublicate.setDisabled(request.isDisabled());
				newDublicate.setRawPassword(request.getRawPassword());
				newDublicate.setEmailId(request.getEmailId());
				newDublicate.setMobileNo(request.getMobileNo());
				newDublicate.setUserdtls(request.getDescription());
				newDublicate.setIpWhitelistFlag(request.getIpWhitelistFlag());
				newDublicate.setAdminFlag(request.getAdminFlag());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setModifiedBy(request.getId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);

				try {
					usersRepository.save(newDublicate);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Basic Auth updated successfully...!\"}",
							new HttpHeaders(), HttpStatus.OK);
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Basic Auth details...!\"}",
							HttpStatus.BAD_REQUEST);
				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				newDublicate.setPwd(new BCryptPasswordEncoder().encode(request.getRawPassword()));
				newDublicate.setDisabled(request.isDisabled());
				newDublicate.setRawPassword(request.getRawPassword());
				newDublicate.setEmailId(request.getEmailId());
				newDublicate.setMobileNo(request.getMobileNo());
				newDublicate.setUsername( request.getUsername());
				newDublicate.setUserdtls(request.getDescription());
				newDublicate.setIpWhitelistFlag(request.getIpWhitelistFlag());
				newDublicate.setAdminFlag(request.getAdminFlag());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setCreatedBy(request.getId());
				newDublicate.setCreatedDate(new Date());
				newDublicate.setModifiedBy(request.getId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setVersionNo(request.getVersionNo() + 1);
				newDublicate.setOperation(request.getOperation());
				//usersRepository.save(newDublicate);
				for (BasicAuthOperationRequest childReq : request.getApiList()) {
					BasicAuthOperation entity = new BasicAuthOperation();
					BeanUtils.copyProperties(entity, childReq);
					entity.setBasicAuthUserId(newDublicate);
					entity.setCreatedBy(request.getId());
					entity.setCreatedDate(new Date());
					entity.setVersionNo(newDublicate.getVersionNo());
					newDublicate.getApiList().add(entity);
				}
				try {
					usersRepository.save(newDublicate);
					cacheClearTask.removeStaticPropertyDetails();
					
					if(request.getOperation().equalsIgnoreCase("D")) {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Basic Auth Delete Operation Initiated successfully...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					}else {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Basic Auth updated successfully...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					}
					
				} catch (Exception ex1) {
					ex1.printStackTrace();
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Basic Auth details...!\"}",
							HttpStatus.BAD_REQUEST);
				}
			}

		} else if (basicAuthList.size() == 2) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"This version Basic Auth cannot be modified, as the updated version is pending for authorization.......!\"}",
						HttpStatus.BAD_REQUEST);

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
				newDublicate.setPwd(new BCryptPasswordEncoder().encode(request.getRawPassword()));
				newDublicate.setUsername(request.getUsername());
				newDublicate.setDisabled(request.isDisabled());
				newDublicate.setRawPassword(request.getRawPassword());
				newDublicate.setEmailId(request.getEmailId());
				newDublicate.setMobileNo(request.getMobileNo());
				newDublicate.setUserdtls(request.getDescription());
				newDublicate.setIpWhitelistFlag(request.getIpWhitelistFlag());
				newDublicate.setAdminFlag(request.getAdminFlag());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(request.getId());
				for (BasicAuthOperationRequest childReq : request.getApiList()) {
					BasicAuthOperation entity = new BasicAuthOperation();
					BeanUtils.copyProperties(entity, childReq);
					entity.setBasicAuthUserId(newDublicate);
					entity.setCreatedBy(request.getId());
					entity.setCreatedDate(new Date());
					entity.setVersionNo(newDublicate.getVersionNo());
					newDublicate.getApiList().add(entity);
				}
				try {
					usersRepository.save(newDublicate);

					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Basic Auth modified successfull..!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex3) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"This operation could not be completed as an error occurred, while saving user details in the database!..!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}
			}
		} else {

			return new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Basic Auth and version not found...!\"}", new HttpHeaders(),
					HttpStatus.BAD_REQUEST);

		}
		return resp;
	}

	public void deleteBasicAuth(Long userId, int versionNo) throws RecordNotFoundException {

		BasicAuthUsersEntity UsersList = null;
		try {
			cacheClearTask.removeBasicAuthDetailsFromCache();
			UsersList = usersRepository.findByUserIdAndVersionNo(userId, versionNo);
		} catch (Exception e) {
			e.printStackTrace();
		}
		if (UsersList == null) {
			throw new RecordNotFoundException("No record found : " + userId);
		} else {
			try {
				usersRepository.deleteByUserIdAndVersionNo(userId, versionNo);
			} catch (Exception e) {
				e.printStackTrace();
				throw new RecordNotFoundException("Record not deleted" + userId);
			}
		}
	}

	public ResponseEntity<Object> authorizeBasicAuth(BasicAuthRequest request) {
		logger.info("*****BasicAuthService.authorizeBasicAuth*****");
		ResponseEntity<Object> resp = null;
		BasicAuthUsersEntity basicAuth = null;
		BasicAuthUsersEntity authStatusRowPresent = null;

		try {
			basicAuth = usersRepository.findByUserIdAndVersionNo(request.getUserId(), request.getVersionNo());

			if (basicAuth == null) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"success\",\"message\":\"Basic Auth not found matching with this userName and version No..!\"}",
						HttpStatus.BAD_REQUEST);

			}
		} catch (Exception ex) {
			logger.error("Exception in findByIdAndVersionNo()", ex);
			resp = new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Unable to fetch the details..!\"}", HttpStatus.BAD_REQUEST);
		}

		if (basicAuth != null) {
			if (request.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {

				try {
					basicAuth.setAuthorizedBy(request.getId());
					basicAuth.setAuthorizedDate(new Date());
					basicAuth.setAuthorizedStatus(request.getAuthorizedStatus());
					usersRepository.save(basicAuth);
					BasicAuthUsersHistoryEntity basicAuthHisEnt = new BasicAuthUsersHistoryEntity();
					basicAuthHisEnt.setUserId(basicAuth.getUserId());
					basicAuthHisEnt.setUsername(basicAuth.getUsername());
					basicAuthHisEnt.setPwd(basicAuth.getPwd());
					basicAuthHisEnt.setDisabled(basicAuth.isDisabled());
					basicAuthHisEnt.setRawPassword(basicAuth.getRawPassword());
					basicAuthHisEnt.setEmailId(basicAuth.getEmailId());
					basicAuthHisEnt.setMobileNo(request.getMobileNo());
					basicAuthHisEnt.setUserdtls(basicAuth.getUserdtls());
					basicAuthHisEnt.setIpWhitelistFlag(basicAuth.getIpWhitelistFlag());
					basicAuthHisEnt.setAccountExpired(basicAuth.isAccountExpired());
					basicAuthHisEnt.setAccountExpired(basicAuth.isAccountExpired());
					basicAuthHisEnt.setAccountLocked(basicAuth.isAccountLocked());
					basicAuthHisEnt.setAccountExpired(basicAuth.isAccountExpired());
					basicAuthHisEnt.setCredentialsExpired(basicAuth.isCredentialsExpired());
					basicAuthHisEnt.setModifiedBy(basicAuth.getModifiedBy());
					basicAuthHisEnt.setUpdatedDate(basicAuth.getUpdatedDate());
					basicAuthHisEnt.setUpdatedDate(new Date());
					basicAuthHisEnt.setAuthorizedBy(basicAuth.getAuthorizedBy());
					basicAuthHisEnt.setAuthorizedDate(basicAuth.getAuthorizedDate());
					basicAuthHisEnt.setAuthorizedStatus(basicAuth.getAuthorizedStatus());
					basicAuthHisEnt.setVersionNo(basicAuth.getVersionNo());
					basicAuthHisEnt.setCreatedBy(basicAuth.getCreatedBy());
					basicAuthHisEnt.setCreatedDate(basicAuth.getCreatedDate());
					basicAuthHisEnt.setOperation(basicAuth.getOperation());
					
					historyRepo.save(basicAuthHisEnt);

					//for (BasicAuthOperationRequest ope: request.getApiList() ) {
					//	operationRepository.deleteById(ope.getId());
					//}
					
					usersRepository.deleteByUserIdAndVersionNoAndAuthorizedStatus(request.getUserId(),
							request.getVersionNo(), ApplicationConstants.REJECT_STATUS);

					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Basic Auth rejected successfully...!\"}",
							HttpStatus.OK);

				} catch (Exception e) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Basic Auth rejected failed...!\"}",
							HttpStatus.BAD_REQUEST);

				}
			} else if (basicAuth.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {

				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Basic Auth already authorized.!\"}", new HttpHeaders(),
						HttpStatus.BAD_REQUEST);
			} else {
				try {
					authStatusRowPresent = usersRepository.findByUserIdAndAuthorizedStatus(request.getUserId(),
							ApplicationConstants.AUTH_STATUS);

				} catch (Exception ex1) {
					logger.error("Exception in findByUserIdAndAuthorizedStatus()", ex1);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Unable to fetch the Basic Auth, please contact team...!\"}",
							HttpStatus.BAD_REQUEST);
				}

				basicAuth.setAuthorizedBy(request.getId());
				basicAuth.setAuthorizedDate(new Date());
				basicAuth.setAuthorizedStatus(request.getAuthorizedStatus());

				if (authStatusRowPresent == null) {
					try {
						usersRepository.save(basicAuth);

						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Basic Auth authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex4) {
						logger.error("Unable to save user", ex4);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"Basic Auth failed to save..!\"}",
								new HttpHeaders(), HttpStatus.BAD_REQUEST);

					}
				} else {
					TransactionStatus transactionStatus = null;
					try {
						DefaultTransactionDefinition def = new DefaultTransactionDefinition();
						def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
						transactionStatus = transactionManager.getTransaction(def);

						BasicAuthUsersHistoryEntity basicAuthuserHistoryEntity = new BasicAuthUsersHistoryEntity();
						basicAuthuserHistoryEntity.setUserId(authStatusRowPresent.getUserId());
						basicAuthuserHistoryEntity.setUsername(authStatusRowPresent.getUsername());
						basicAuthuserHistoryEntity.setPwd(authStatusRowPresent.getPwd());
						basicAuthuserHistoryEntity.setDisabled(authStatusRowPresent.isDisabled());
						basicAuthuserHistoryEntity.setRawPassword(authStatusRowPresent.getRawPassword());
						basicAuthuserHistoryEntity.setUserdtls(authStatusRowPresent.getUserdtls());
						basicAuthuserHistoryEntity.setIpWhitelistFlag(authStatusRowPresent.getIpWhitelistFlag());
						basicAuthuserHistoryEntity.setAdminFlag(authStatusRowPresent.getAdminFlag());
						basicAuthuserHistoryEntity.setAccountExpired(authStatusRowPresent.isAccountExpired());
						basicAuthuserHistoryEntity.setAccountLocked(authStatusRowPresent.isAccountLocked());
						basicAuthuserHistoryEntity.setAccountExpired(authStatusRowPresent.isAccountExpired());
						basicAuthuserHistoryEntity.setCredentialsExpired(authStatusRowPresent.isCredentialsExpired());
						basicAuthuserHistoryEntity.setModifiedBy(authStatusRowPresent.getModifiedBy());
						basicAuthuserHistoryEntity.setUpdatedDate(authStatusRowPresent.getUpdatedDate());
						basicAuthuserHistoryEntity.setUpdatedDate(new Date());
						basicAuthuserHistoryEntity.setAuthorizedBy(authStatusRowPresent.getAuthorizedBy());
						basicAuthuserHistoryEntity.setAuthorizedDate(authStatusRowPresent.getAuthorizedDate());
						basicAuthuserHistoryEntity.setAuthorizedStatus(authStatusRowPresent.getAuthorizedStatus());
						basicAuthuserHistoryEntity.setVersionNo(authStatusRowPresent.getVersionNo());
						basicAuthuserHistoryEntity.setCreatedBy(authStatusRowPresent.getCreatedBy());
						basicAuthuserHistoryEntity.setCreatedDate(authStatusRowPresent.getCreatedDate());
						basicAuthuserHistoryEntity.setOperation(authStatusRowPresent.getOperation());

						usersRepository.save(basicAuth);
						cacheClearTask.removeBasicAuthDetailsFromCache();

						for (BasicAuthOperation ope: authStatusRowPresent.getApiList()) {
							operationRepository.deleteById(ope.getId());
						}

						usersRepository.deleteByUserIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getUserId(), authStatusRowPresent.getVersionNo(), ApplicationConstants.AUTH_STATUS);

						if(basicAuth.getOperation().equalsIgnoreCase("D")) {
							usersRepository.deleteByUserIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getUserId(), authStatusRowPresent.getVersionNo()+1, ApplicationConstants.AUTH_STATUS);
						}
						
						try {
							historyRepo.save(basicAuthuserHistoryEntity);
						} catch (Exception e) {
							e.printStackTrace();
							return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"failed to authorize Basic Auth..!\"}", new HttpHeaders(), HttpStatus.BAD_REQUEST);
						}
						transactionManager.commit(transactionStatus);
						return new ResponseEntity<Object>( "{\"status\": \"success\",\"message\":\"Basic Auth authorized successfull..!\"}", new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex2) {
						if (transactionStatus != null) {
							transactionManager.rollback(transactionStatus);
						}
						logger.error("Unable to save holiday", ex2);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Basic Auth authorized Successfully..!\"}",
								HttpStatus.OK);

					}
				}
			}
		} else {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Basic Auth not found..!\"}",
					HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

	public BasicAuthUsersEntity findById(Long id, int versionNo) throws RecordNotFoundException {

		BasicAuthUsersEntity userData = null;
		try {
			userData = usersRepository.findByUserIdAndVersionNo(id, versionNo);
		} catch (Exception e) {
			e.printStackTrace();
		}
		if (userData == null) {
			throw new RecordNotFoundException("No record found : " + id);
		}
		return userData;

	}

	public void exportBasicAuthExcel(HttpServletResponse response) {
		logger.info("*****BasicAuthService.exportBasicAuthExcel*****");

		List<Object[]> loginUsers = usersRepository.getAllBasicAuthData();

		response.setContentType("application/vnd.ms-excel");
		response.setHeader("Content-Disposition", "attachment; filename=Basic_Auth_Report.xlsx");
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			XSSFSheet sheet = workbook.createSheet("Basic Auth Report");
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
			headerRow.createCell(0).setCellValue("Si No");
			headerRow.createCell(1).setCellValue("ID");
			headerRow.createCell(2).setCellValue("Username");
			headerRow.createCell(3).setCellValue("Password");
			headerRow.createCell(4).setCellValue("Disabled");
			headerRow.createCell(5).setCellValue("Account Expired");
			headerRow.createCell(6).setCellValue("Account Locked");
			headerRow.createCell(7).setCellValue("Credentials Expired");
			headerRow.createCell(8).setCellValue("Raw Password");
			headerRow.createCell(9).setCellValue("Description");
			headerRow.createCell(10).setCellValue("Ip Whitelist Flag");
			headerRow.createCell(11).setCellValue("Created Date");
			headerRow.createCell(12).setCellValue("Created By");
			headerRow.createCell(13).setCellValue("Updated Date");
			headerRow.createCell(14).setCellValue("Modified By");
			headerRow.createCell(15).setCellValue("Version No");
			headerRow.createCell(16).setCellValue("Authorized By");
			headerRow.createCell(17).setCellValue("Authorized Date");
			headerRow.createCell(18).setCellValue("Authorized Status");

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
				dataRow.getCell(11).setCellStyle(dateCellStyle);
				dataRow.createCell(12).setCellValue(loginUser[18] != null ? loginUser[18].toString() : "");
				dataRow.createCell(13).setCellValue(loginUser[12] != null ? loginUser[12].toString() : "");
				dataRow.getCell(13).setCellStyle(dateCellStyle);
				dataRow.createCell(14).setCellValue(loginUser[19] != null ? loginUser[19].toString() : "");
				dataRow.createCell(15).setCellValue(loginUser[14] != null ? loginUser[14].toString() : "");
				dataRow.createCell(16).setCellValue(loginUser[20] != null ? loginUser[20].toString() : "");
				dataRow.createCell(17).setCellValue(loginUser[16] != null ? loginUser[16].toString() : "");
				dataRow.getCell(17).setCellStyle(dateCellStyle);
				dataRow.createCell(18).setCellValue(loginUser[17] != null ? loginUser[17].toString() : "");

				int widthUnits = 10 * 256;
				dataRow.getSheet().setColumnWidth(dataRow.getLastCellNum(), widthUnits);

				for (int i = 0; i < dataRow.getLastCellNum(); i++) {
					dataRow.getCell(i).setCellStyle(borderCellStyle);
				}
			}

			workbook.write(response.getOutputStream());
		} catch (IOException e) {
			throw new RuntimeException("Unable to export Basic Auth to Excel", e);
		}
	}

	public void deleteBasicAuthOperation(Integer id) throws RecordNotFoundException {
		try {
			cacheClearTask.removeBasicAuthDetailsFromCache();
			operationRepository.deleteData(id);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
