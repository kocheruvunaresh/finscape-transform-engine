package com.finscape.configurator.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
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
import org.springframework.stereotype.Component;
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
import com.finscape.commonlib.dto.IpWhitelistDTO;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.IPWhitelistHistoryEntity;
import com.finscape.commonlib.repository.IpWhiteListHistoryRepository;
import com.finscape.commonlib.repository.IpWhitelistRepository;
import com.finscape.commonlib.repository.IpWhitelistSpecification;
import com.finscape.commonlib.repository.ServiceChannelRepository;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;
import com.finscape.commonlib.request.IpWhitelistRequest;
import com.finscape.commonlib.request.IpWhitelistSearch;

@Service
@Component
public class IpWhitelistService {

	static Logger logger = LoggerFactory.getLogger(IpWhitelistService.class);

	@Autowired
	IpWhitelistRepository ipWhitelistRepository;

	@Autowired
	IpWhiteListHistoryRepository ipHistoryRepo;

	@Autowired
	ServiceDefinitionRepository repository;

	@Autowired
	PlatformTransactionManager transactionManager;

	@Autowired
	ServiceChannelRepository channelRepository;

	@Autowired
	CacheClearTask cacheClearTask;

	public ResponseEntity<Object> addIpWhitelist(IpWhitelistRequest operationObj) {
		ResponseEntity<Object> response = null;
		Integer lastId = null;

		try {
			lastId = (ipWhitelistRepository.getNextId() == null ? 0 : ipWhitelistRepository.getNextId()) + 1;

		} catch (Exception ex) {
			logger.error("Unable to fetch user getNextId :", ex);
			List<String> errors = new ArrayList<>();
			errors.add(ex.getMessage());
			response = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Unable to generate the id.\"}", HttpStatus.BAD_REQUEST);
		}
		try {

			IPWhitelistEntity ipWhitelist = new IPWhitelistEntity();
			ipWhitelist.setId(lastId);
			ipWhitelist.setChannelId(operationObj.getChannelId());
			ipWhitelist.setServiceId(operationObj.getServiceId());
			ipWhitelist.setOperationId(operationObj.getOperationId());
			ipWhitelist.setBasicAuthId(operationObj.getBasicAuthId());
			ipWhitelist.setIpDetails(operationObj.getIpDetails());
			ipWhitelist.setCreatedBy(operationObj.getUserId());
			ipWhitelist.setCreatedDate(new Date());
			ipWhitelist.setVersionNo(1);
			ipWhitelist.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
			cacheClearTask.removeIPWhiteListDetails();
			ipWhitelistRepository.save(ipWhitelist);
		} catch (Exception e) {
			response = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Fail to add ipWhitelist.\"}",
					new HttpHeaders(), HttpStatus.BAD_REQUEST);
		}

		response = new ResponseEntity<Object>(
				"{\"status\": \"success\",\"message\":\"ipWhitelist is added successfully.\"}", new HttpHeaders(),
				HttpStatus.OK);

		return response;
	}

	public Map<String, Object> findPagination(IpWhitelistSearch ipWhitelistSearch, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		IpWhitelistSpecification spec = new IpWhitelistSpecification(ipWhitelistSearch);
		Page<IPWhitelistEntity> pageResult = null;
		Page<IpWhitelistDTO> dtos;
		Map<String, Object> response = new HashMap<>();

		try {

			pageResult = ipWhitelistRepository.findAll(spec, paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, IpWhitelistDTO.class));

			response.put("ipWhitelistDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;

	}

	public ResponseEntity<Object> updateIpWhitelist(IpWhitelistRequest request) {
		ResponseEntity<Object> resp = null;
		List<IPWhitelistEntity> ipList = null;
		try {
			ipList = ipWhitelistRepository.findById(request.getId());
		} catch (Exception ex) {
			logger.info("Exception in IPWhitelistEntityService(getById()");
			resp = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Failed to update the IPWhiteList...!\"}",
					HttpStatus.BAD_REQUEST);
		}

		IPWhitelistEntity newDublicate = new IPWhitelistEntity();
		for (IPWhitelistEntity ipEntity : ipList) {
			if (ipEntity.getVersionNo() == request.getVersionNo()) {
				newDublicate.setId(ipEntity.getId());
				newDublicate.setChannelId(ipEntity.getChannelId());
				newDublicate.setServiceId(ipEntity.getServiceId());
				newDublicate.setOperationId(ipEntity.getOperationId());
				newDublicate.setBasicAuthId(ipEntity.getBasicAuthId());
				newDublicate.setIpDetails(ipEntity.getIpDetails());
				newDublicate.setModifiedBy(ipEntity.getModifiedBy());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(ipEntity.getAuthorizedBy());
				newDublicate.setAuthorizedDate(ipEntity.getAuthorizedDate());
				newDublicate.setAuthorizedStatus(ipEntity.getAuthorizedStatus());
				newDublicate.setVersionNo(ipEntity.getVersionNo());
				newDublicate.setCreatedBy(ipEntity.getCreatedBy());
				newDublicate.setCreatedDate(ipEntity.getCreatedDate());
			}
		}

		if (ipList.size() == 1) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {

				newDublicate.setId(request.getId());
				newDublicate.setChannelId(request.getChannelId());
				newDublicate.setServiceId(request.getServiceId());
				newDublicate.setOperationId(request.getOperationId());
				newDublicate.setBasicAuthId(request.getBasicAuthId());
				newDublicate.setIpDetails(request.getIpDetails());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setVersionNo(newDublicate.getVersionNo());

				try {
					ipWhitelistRepository.save(newDublicate);
					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"IPWhiteList updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex6) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the IPWhiteList...!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.REJECT_STATUS)) {
				newDublicate.setChannelId(request.getChannelId());
				newDublicate.setServiceId(request.getServiceId());
				newDublicate.setOperationId(request.getOperationId());
				newDublicate.setBasicAuthId(request.getBasicAuthId());
				newDublicate.setIpDetails(request.getIpDetails());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);

				try {
					ipWhitelistRepository.save(newDublicate);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"IPWhiteList updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the IPWhiteList...!\"}",
							HttpStatus.BAD_REQUEST);
				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				newDublicate.setChannelId(request.getChannelId());
				newDublicate.setServiceId(request.getServiceId());
				newDublicate.setOperationId(request.getOperationId());
				newDublicate.setBasicAuthId(request.getBasicAuthId());
				newDublicate.setIpDetails(request.getIpDetails());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setCreatedBy(request.getUserId());
				newDublicate.setCreatedDate(new Date());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setVersionNo(request.getVersionNo() + 1);
				newDublicate.setOperation(request.getOperation());

				try {
					cacheClearTask.removeIPWhiteListDetails();
					ipWhitelistRepository.save(newDublicate);
					if ("D".equals(request.getOperation())) {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"IPWhiteList Delete operation Intiated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					} else {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"IPWhiteList updated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					}
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the IPWhiteList......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			}

		} else if (ipList.size() == 2) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"This version IPWhiteList cannot be modified, as the updated version is pending for authorization.......!\"}",
						HttpStatus.BAD_REQUEST);

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
				newDublicate.setChannelId(request.getChannelId());
				newDublicate.setServiceId(request.getServiceId());
				newDublicate.setOperationId(request.getOperationId());
				newDublicate.setBasicAuthId(request.getBasicAuthId());
				newDublicate.setIpDetails(request.getIpDetails());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(request.getUserId());

				try {
					cacheClearTask.removeIPWhiteListDetails();
					ipWhitelistRepository.save(newDublicate);

					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"IPWhiteList modified successfull..!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex3) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"This operation could not be completed as an error occurred, while saving user details in the database!..!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}
			}
		} else {

			return new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"IPWhiteList and version not found...!\"}", new HttpHeaders(),
					HttpStatus.BAD_REQUEST);

		}
		return resp;
	}

	public ResponseEntity<Object> deleteIpWhitelist(int id, int versionNo) throws RecordNotFoundException {
		ResponseEntity<Object> response;
		IPWhitelistEntity iPWhitelist = null;
		try {
			iPWhitelist = ipWhitelistRepository.findByIdAndVersionNo(id, versionNo);
		} catch (Exception e) {
			e.printStackTrace();
		}

		if (iPWhitelist == null) {
			throw new RecordNotFoundException("No record found : " + id);
		} else {
			try {
				cacheClearTask.removeIPWhiteListDetails();
				IPWhitelistHistoryEntity ipHistoryEntity = new IPWhitelistHistoryEntity();
				ipHistoryEntity.setId(iPWhitelist.getId());
				ipHistoryEntity.setChannelId(iPWhitelist.getChannelId());
				ipHistoryEntity.setServiceId(iPWhitelist.getServiceId());
				ipHistoryEntity.setOperationId(iPWhitelist.getOperationId());
				ipHistoryEntity.setBasicAuthId(iPWhitelist.getBasicAuthId());
				ipHistoryEntity.setIpDetails(iPWhitelist.getIpDetails());
				ipHistoryEntity.setModifiedBy(iPWhitelist.getModifiedBy());
				ipHistoryEntity.setUpdatedDate(iPWhitelist.getUpdatedDate());
				ipHistoryEntity.setAuthorizedBy(iPWhitelist.getAuthorizedBy());
				ipHistoryEntity.setAuthorizedDate(iPWhitelist.getAuthorizedDate());
				ipHistoryEntity.setAuthorizedStatus(iPWhitelist.getAuthorizedStatus());
				ipHistoryEntity.setVersionNo(iPWhitelist.getVersionNo());
				ipHistoryEntity.setCreatedBy(iPWhitelist.getCreatedBy());
				ipHistoryEntity.setCreatedDate(iPWhitelist.getCreatedDate());

				ipHistoryRepo.save(ipHistoryEntity);
				ipWhitelistRepository.deleteByIdAndVersionNo(id, versionNo);
				return response = new ResponseEntity<Object>(
						"{\"status\": \"success\",\"message\":\"Record deleted.\"}", new HttpHeaders(), HttpStatus.OK);
			} catch (Exception e) {

				e.printStackTrace();
				throw new RecordNotFoundException("Record not deleted" + id);
			}
		}

	}

	public ResponseEntity<Object> authorizeIpWhiteList(IpWhitelistRequest request) {
		logger.info("*****IpWhitelistService.authorizeIpWhiteList*****");
		ResponseEntity<Object> resp = null;
		IPWhitelistEntity iPWhiteList = null;
		IPWhitelistEntity authStatusRowPresent = null;

		try {
			iPWhiteList = ipWhitelistRepository.findByIdAndVersionNo(request.getId(), request.getVersionNo());

			if (iPWhiteList == null) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"IpWhiteList not found matching with this version No..!\"}",
						HttpStatus.BAD_REQUEST);

			}
		} catch (Exception ex) {
			logger.error("Exception in findByIdAndVersionNo()", ex);

			resp = new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Unable to fetch the details..!\"}", HttpStatus.BAD_REQUEST);
		}

		if (iPWhiteList != null) {
			if (request.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {

				try {
					iPWhiteList.setAuthorizedBy(request.getUserId());
					iPWhiteList.setAuthorizedDate(new Date());
					iPWhiteList.setAuthorizedStatus(request.getAuthorizedStatus());
					iPWhiteList.setModifiedBy(request.getUserId());
					iPWhiteList.setUpdatedDate(new Date());
					cacheClearTask.removeIPWhiteListDetails();
					ipWhitelistRepository.save(iPWhiteList);

					IPWhitelistHistoryEntity ipHistory = new IPWhitelistHistoryEntity();
					ipHistory.setId(iPWhiteList.getId());
					ipHistory.setChannelId(iPWhiteList.getChannelId());
					ipHistory.setServiceId(iPWhiteList.getServiceId());
					ipHistory.setOperationId(iPWhiteList.getOperationId());
					ipHistory.setBasicAuthId(iPWhiteList.getBasicAuthId());
					ipHistory.setIpDetails(iPWhiteList.getIpDetails());
					ipHistory.setModifiedBy(iPWhiteList.getModifiedBy());
					ipHistory.setUpdatedDate(iPWhiteList.getUpdatedDate());
					ipHistory.setAuthorizedBy(iPWhiteList.getAuthorizedBy());
					ipHistory.setAuthorizedDate(iPWhiteList.getAuthorizedDate());
					ipHistory.setAuthorizedStatus(iPWhiteList.getAuthorizedStatus());
					ipHistory.setVersionNo(iPWhiteList.getVersionNo());
					ipHistory.setCreatedBy(iPWhiteList.getCreatedBy());
					ipHistory.setCreatedDate(iPWhiteList.getCreatedDate());
					ipHistory.setOperation(iPWhiteList.getOperation());
					
					ipHistoryRepo.save(ipHistory);

					ipWhitelistRepository.deleteByIdAndVersionNoAndAuthorizedStatus(request.getId(),
							request.getVersionNo(), ApplicationConstants.REJECT_STATUS);

					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"IpWhiteList rejected successfully...!\"}",
							HttpStatus.OK);

				} catch (Exception e) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to reject IpWhiteList...!\"}",
							HttpStatus.BAD_REQUEST);

				}
			} else if (iPWhiteList.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {

				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"IpWhiteList already authorized.!\"}", new HttpHeaders(),
						HttpStatus.BAD_REQUEST);
			} else {
				try {
					authStatusRowPresent = ipWhitelistRepository.findByIdAndAuthorizedStatus(request.getId(),
							ApplicationConstants.AUTH_STATUS);

				} catch (Exception ex1) {
					logger.error("Exception in findByIdAndAuthorizedStatus()", ex1);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Unable to fetch the IpWhiteList, please contact team...!\"}",
							HttpStatus.BAD_REQUEST);
				}

				iPWhiteList.setAuthorizedBy(request.getUserId());
				iPWhiteList.setAuthorizedDate(new Date());
				iPWhiteList.setAuthorizedStatus(request.getAuthorizedStatus());
				iPWhiteList.setModifiedBy(request.getUserId());
				iPWhiteList.setUpdatedDate(new Date());

				if (authStatusRowPresent == null) {
					try {
						ipWhitelistRepository.save(iPWhiteList);

						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"IpWhiteList authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex4) {
						logger.error("Unable to save user", ex4);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"IpWhiteList failed to save..!\"}",
								new HttpHeaders(), HttpStatus.BAD_REQUEST);

					}
				} else {
					TransactionStatus transactionStatus = null;
					try {
						DefaultTransactionDefinition def = new DefaultTransactionDefinition();
						def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
						transactionStatus = transactionManager.getTransaction(def);

						IPWhitelistHistoryEntity ipHistoryEntity = new IPWhitelistHistoryEntity();
						ipHistoryEntity.setId(authStatusRowPresent.getId());
						ipHistoryEntity.setChannelId(authStatusRowPresent.getChannelId());
						ipHistoryEntity.setServiceId(authStatusRowPresent.getServiceId());
						ipHistoryEntity.setOperationId(authStatusRowPresent.getOperationId());
						ipHistoryEntity.setBasicAuthId(authStatusRowPresent.getBasicAuthId());
						ipHistoryEntity.setIpDetails(authStatusRowPresent.getIpDetails());
						ipHistoryEntity.setModifiedBy(authStatusRowPresent.getModifiedBy());
						ipHistoryEntity.setUpdatedDate(authStatusRowPresent.getUpdatedDate());
						ipHistoryEntity.setUpdatedDate(new Date());
						ipHistoryEntity.setAuthorizedBy(authStatusRowPresent.getAuthorizedBy());
						ipHistoryEntity.setAuthorizedDate(authStatusRowPresent.getAuthorizedDate());
						ipHistoryEntity.setAuthorizedStatus(authStatusRowPresent.getAuthorizedStatus());
						ipHistoryEntity.setVersionNo(authStatusRowPresent.getVersionNo());
						ipHistoryEntity.setCreatedBy(authStatusRowPresent.getCreatedBy());
						ipHistoryEntity.setCreatedDate(authStatusRowPresent.getCreatedDate());
						ipHistoryEntity.setOperation(authStatusRowPresent.getOperation());

						iPWhiteList.setModifiedBy(iPWhiteList.getModifiedBy());
						iPWhiteList.setUpdatedDate(iPWhiteList.getUpdatedDate());
						ipWhitelistRepository.save(iPWhiteList);
						cacheClearTask.removeIPWhiteListDetails();
						
						ipWhitelistRepository.deleteByIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getId(),
								authStatusRowPresent.getVersionNo(), ApplicationConstants.AUTH_STATUS);
						
						if("D".equalsIgnoreCase(iPWhiteList.getOperation())) {
							ipWhitelistRepository.deleteByIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getId(),
									authStatusRowPresent.getVersionNo()+1, ApplicationConstants.AUTH_STATUS);
							}
						try {

							ipHistoryRepo.save(ipHistoryEntity);
						} catch (Exception e) {
							e.printStackTrace();
							return new ResponseEntity<Object>(
									"{\"status\": \"fail\",\"message\":\"failed to authorize IpWhiteList..!\"}",
									new HttpHeaders(), HttpStatus.BAD_REQUEST);
						}
						transactionManager.commit(transactionStatus);
						return new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"IpWhiteList authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex2) {
						if (transactionStatus != null) {
							transactionManager.rollback(transactionStatus);
						}
						logger.error("Unable to save IpWhiteList", ex2);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"IpWhiteList authorized Successfully..!\"}",
								HttpStatus.OK);
					}
				}
			}
		} else {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"IpWhiteList not found..!\"}",
					HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

	public IPWhitelistEntity findById(int id, int versionNo) throws RecordNotFoundException {
		IPWhitelistEntity userData = null;
		try {
			userData = ipWhitelistRepository.findByIdAndVersionNo(id, versionNo);
		} catch (Exception e) {
			e.printStackTrace();
		}
		if (userData == null) {
			throw new RecordNotFoundException("No record found : " + id);
		}
		return userData;
	}

	public void exportIpListExcel(HttpServletResponse response) {
		logger.info("*****IpWhitelistService.exportIpListExcel*****");

		List<Object[]> loginUsers = ipWhitelistRepository.getAllIpWhiteListData();

		response.setContentType("application/vnd.ms-excel");
		response.setHeader("Content-Disposition", "attachment; filename=Ip_White_List_Report.xlsx");
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			XSSFSheet sheet = workbook.createSheet("Ip White List");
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
			headerRow.createCell(2).setCellValue("Channel Id");
			headerRow.createCell(3).setCellValue("Service Id");
			headerRow.createCell(4).setCellValue("Operation Id");
			headerRow.createCell(5).setCellValue("Basic Auth Id");
			headerRow.createCell(6).setCellValue("Ip Details");
			headerRow.createCell(7).setCellValue("Created Date");
			headerRow.createCell(8).setCellValue("Created By");
			headerRow.createCell(9).setCellValue("Updated Date");
			headerRow.createCell(10).setCellValue("Modified By");
			headerRow.createCell(11).setCellValue("Version No");
			headerRow.createCell(12).setCellValue("Authorized By");
			headerRow.createCell(13).setCellValue("Authorized Date");
			headerRow.createCell(14).setCellValue("Authorized Status");

			sheet.setColumnWidth(0, 5 * 256);
			sheet.setColumnWidth(1, 5 * 256);
			headerStyle.setFont(boldFont);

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
				dataRow.getCell(7).setCellStyle(dateCellStyle);
				dataRow.createCell(8).setCellValue(loginUser[14] != null ? loginUser[14].toString() : "");
				dataRow.createCell(9).setCellValue(loginUser[8] != null ? loginUser[8].toString() : "");
				dataRow.getCell(9).setCellStyle(dateCellStyle);
				dataRow.createCell(10).setCellValue(loginUser[15] != null ? loginUser[15].toString() : "");
				dataRow.createCell(11).setCellValue(loginUser[10] != null ? loginUser[10].toString() : "");
				dataRow.createCell(12).setCellValue(loginUser[16] != null ? loginUser[16].toString() : "");
				dataRow.createCell(13).setCellValue(loginUser[12] != null ? loginUser[12].toString() : "");
				dataRow.getCell(13).setCellStyle(dateCellStyle);
				dataRow.createCell(14).setCellValue(loginUser[13] != null ? loginUser[13].toString() : "");

				int widthUnits = 10 * 256;
				dataRow.getSheet().setColumnWidth(dataRow.getLastCellNum(), widthUnits);

				Cell cell = dataRow.createCell(dataRow.getLastCellNum());
				cell.setCellStyle(workbook.createCellStyle());
				XSSFFont font = workbook.createFont();
				font.setFontHeightInPoints((short) 10);
				cell.getCellStyle().setFont(font);

				for (int i = 0; i < dataRow.getLastCellNum(); i++) {
					dataRow.getCell(i).setCellStyle(borderCellStyle);
				}
			}

			workbook.write(response.getOutputStream());
		} catch (IOException e) {
			throw new RuntimeException("Unable to export Ip WhiteList to Excel", e);
		}
	}
}
