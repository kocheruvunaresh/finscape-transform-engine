package com.finscape.configurator.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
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
import com.finscape.commonlib.dto.StaticPropertyDTO;
import com.finscape.commonlib.model.StaticPropertyEntity;
import com.finscape.commonlib.model.StaticPropertyHistoryEntity;
import com.finscape.commonlib.repository.StaticPropHistoryRepo;
import com.finscape.commonlib.repository.StaticPropertyRepository;
import com.finscape.commonlib.repository.StaticPropertySpecification;
import com.finscape.commonlib.request.StaticPropertyRequest;
import com.finscape.commonlib.request.StaticPropertySearch;

@Service
public class StaticPropertyService {

	static Logger logger = LoggerFactory.getLogger(StaticPropertyService.class);

	@Autowired
	CacheClearTask cacheClearTask;

	@Autowired
	PlatformTransactionManager transactionManager;

	@Autowired
	StaticPropertyRepository staticPropertyRepository;

	@Autowired
	StaticPropHistoryRepo historyRepository;

	public ResponseEntity<Object> addProperty(StaticPropertyRequest propertyRequest) {
		ResponseEntity<Object> response = null;
		Integer lastId = null;

		try {
			lastId = (staticPropertyRepository.getNextId() == null ? 0 : staticPropertyRepository.getNextId()) + 1;

		} catch (Exception ex) {
			logger.error("Unable to fetch user getNextId :", ex);
			List<String> errors = new ArrayList<>();
			errors.add(ex.getMessage());
			response = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Unable to generate the id.\"}", HttpStatus.BAD_REQUEST);
		}

		StaticPropertyEntity findByPrptyName = staticPropertyRepository.findByPrptyName(propertyRequest.getPrptyName());
		if (findByPrptyName == null) {
			StaticPropertyEntity property = new StaticPropertyEntity();
			property.setId(lastId);
			property.setPrptyName(propertyRequest.getPrptyName());
			property.setPrptyValue(propertyRequest.getPrptyValue());
			property.setCreatedBy(propertyRequest.getUserId());
			property.setCreatedDate(new Date());
			property.setVersionNo(1);
			property.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
			staticPropertyRepository.save(property);
			cacheClearTask.removeStaticPropertyDetails();
			response = new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Static property is added successfully.\"}",
					new HttpHeaders(), HttpStatus.OK);
		} else {

			response = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Static property alredy exist...!\"}", new HttpHeaders(),
					HttpStatus.BAD_REQUEST);
		}
		return response;
	}

	public Map<String, Object> findPaginated(StaticPropertySearch propertySearch, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		StaticPropertySpecification spec = new StaticPropertySpecification(propertySearch);
		Page<StaticPropertyEntity> pageResult = null;
		Page<StaticPropertyDTO> dtos;
		Map<String, Object> response = new HashMap<>();

		try {
			pageResult = staticPropertyRepository.findAll(spec, paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, StaticPropertyDTO.class));

			response.put("propertyDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;
	}

	public ResponseEntity<Object> updateProperty(StaticPropertyRequest request) {

		logger.info("In StaticPropertyService.updateProperty()");
		ResponseEntity<Object> resp = null;
		List<StaticPropertyEntity> staticEntity = null;
		try {
			staticEntity = staticPropertyRepository.fetchListById(request.getId());

		} catch (Exception ex) {
			logger.info("Exception in StaticPropertyService(getById()");
			resp = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Failed to update the Static property...!\"}",
					HttpStatus.BAD_REQUEST);
		}

		StaticPropertyEntity newDublicate = new StaticPropertyEntity();
		for (StaticPropertyEntity staticProp : staticEntity) {
			if (staticProp.getVersionNo() == request.getVersionNo()) {
				newDublicate.setId(staticProp.getId());
				newDublicate.setPrptyName(staticProp.getPrptyName());
				newDublicate.setPrptyValue(staticProp.getPrptyValue());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(staticProp.getAuthorizedBy());
				newDublicate.setAuthorizedDate(staticProp.getAuthorizedDate());
				newDublicate.setAuthorizedStatus(staticProp.getAuthorizedStatus());
				newDublicate.setVersionNo(staticProp.getVersionNo());
				newDublicate.setCreatedBy(staticProp.getCreatedBy());
				newDublicate.setCreatedDate(staticProp.getCreatedDate());
			}
		}

		if (staticEntity.size() == 1) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {

				newDublicate.setId(request.getId());
				newDublicate.setPrptyName(newDublicate.getPrptyName());
				newDublicate.setPrptyValue(request.getPrptyValue());
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setVersionNo(newDublicate.getVersionNo());

				try {
					staticPropertyRepository.save(newDublicate);
					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Static property updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex6) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Static property...!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.REJECT_STATUS)) {
				newDublicate.setPrptyName(newDublicate.getPrptyName());
				newDublicate.setPrptyValue(request.getPrptyValue());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setModifiedBy(request.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);

				try {
					staticPropertyRepository.save(newDublicate);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Static property updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Static property......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				newDublicate.setPrptyName(newDublicate.getPrptyName());
				newDublicate.setPrptyValue(request.getPrptyValue());
				newDublicate.setUpdatedDate(new Date());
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
					cacheClearTask.removeStaticPropertyDetails();

					staticPropertyRepository.save(newDublicate);
					if ( "D".equals(request.getOperation())) {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Static property Delete operation Intiated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					} else {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Static property updated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					}
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Static property......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			}

		} else if (staticEntity.size() == 2) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"This version Static property cannot be modified, as the updated version is pending for authorization.......!\"}",
						HttpStatus.BAD_REQUEST);

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
				newDublicate.setPrptyName(newDublicate.getPrptyName());
				newDublicate.setPrptyValue(request.getPrptyValue());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(request.getUserId());

				try {
					staticPropertyRepository.save(newDublicate);

					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Static property modified successfull..!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex3) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"This operation could not be completed as an error occurred, while saving user details in the database!..!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}
			}
		} else {

			return new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Static property and version not found...!\"}",
					new HttpHeaders(), HttpStatus.BAD_REQUEST);

		}
		return resp;

	}

	public void deleteProperty(int id, int versionNo) throws RecordNotFoundException {
		StaticPropertyEntity StaticPropertyEntity = null;
		try {
			StaticPropertyEntity = staticPropertyRepository.findByIdAndVersionNo(id, versionNo);

		} catch (Exception e) {
			e.printStackTrace();
		}
		if (StaticPropertyEntity == null) {
			throw new RecordNotFoundException("No record found : " + id);
		} else {
			try {
				cacheClearTask.removeStaticPropertyDetails();
				staticPropertyRepository.deleteByIdAndVersionNo(id, versionNo);
				StaticPropertyHistoryEntity staticHistoryEntity = new StaticPropertyHistoryEntity();

				staticHistoryEntity.setId(StaticPropertyEntity.getId());
				staticHistoryEntity.setPrptyName(StaticPropertyEntity.getPrptyName());
				staticHistoryEntity.setPrptyValue(StaticPropertyEntity.getPrptyValue());
				staticHistoryEntity.setModifiedBy(StaticPropertyEntity.getModifiedBy());
				staticHistoryEntity.setUpdatedDate(StaticPropertyEntity.getUpdatedDate());
				staticHistoryEntity.setAuthorizedBy(StaticPropertyEntity.getAuthorizedBy());
				staticHistoryEntity.setAuthorizedDate(StaticPropertyEntity.getAuthorizedDate());
				staticHistoryEntity.setAuthorizedStatus(StaticPropertyEntity.getAuthorizedStatus());
				staticHistoryEntity.setVersionNo(StaticPropertyEntity.getVersionNo());
				staticHistoryEntity.setCreatedBy(StaticPropertyEntity.getCreatedBy());
				staticHistoryEntity.setCreatedDate(StaticPropertyEntity.getCreatedDate());
				staticHistoryEntity.setModifiedBy(StaticPropertyEntity.getModifiedBy());
				staticHistoryEntity.setUpdatedDate(StaticPropertyEntity.getUpdatedDate());

				cacheClearTask.removeStaticPropertyDetails();
				historyRepository.save(staticHistoryEntity);

				cacheClearTask.removeStaticPropertyDetails();
				staticPropertyRepository.deleteByIdAndVersionNo(StaticPropertyEntity.getId(),
						StaticPropertyEntity.getVersionNo());

			} catch (Exception e) {

				e.printStackTrace();
				throw new RecordNotFoundException("Record not deleted" + id);
			}
		}

	}

	public ResponseEntity<Object> authorizeProperty(StaticPropertyRequest request) {
		logger.info("*****StaticPropertyService.authorizeStatic property*****");
		ResponseEntity<Object> resp = null;
		StaticPropertyEntity staticProp = null;
		StaticPropertyEntity authStatusRowPresent = null;

		try {
			staticProp = staticPropertyRepository.findByIdAndVersionNo(request.getId(), request.getVersionNo());

			if (staticProp == null) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Static property not found matching with this version No..!\"}",
						HttpStatus.BAD_REQUEST);

			}
		} catch (Exception ex) {
			logger.error("Exception in findByIdAndVersionNo()", ex);

			resp = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Unable to fetch the details..!\"}", HttpStatus.BAD_REQUEST);
		}

		if (staticProp != null) {
			if (request.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {

				try {
					staticProp.setAuthorizedBy(request.getUserId());
					staticProp.setAuthorizedDate(new Date());
					staticProp.setAuthorizedStatus(request.getAuthorizedStatus());
					staticProp.setModifiedBy(request.getUserId());
					staticProp.setUpdatedDate(new Date());
					cacheClearTask.removeStaticPropertyDetails();
					staticPropertyRepository.save(staticProp);

					StaticPropertyHistoryEntity staticHistoryEntity = new StaticPropertyHistoryEntity();
					staticHistoryEntity.setId(staticProp.getId());
					staticHistoryEntity.setPrptyName(staticProp.getPrptyName());
					staticHistoryEntity.setPrptyValue(staticProp.getPrptyValue());
					staticHistoryEntity.setModifiedBy(staticProp.getModifiedBy());
					staticHistoryEntity.setUpdatedDate(staticProp.getUpdatedDate());
					staticHistoryEntity.setAuthorizedBy(staticProp.getAuthorizedBy());
					staticHistoryEntity.setAuthorizedDate(staticProp.getAuthorizedDate());
					staticHistoryEntity.setAuthorizedStatus(staticProp.getAuthorizedStatus());
					staticHistoryEntity.setVersionNo(staticProp.getVersionNo());
					staticHistoryEntity.setCreatedBy(staticProp.getCreatedBy());
					staticHistoryEntity.setCreatedDate(staticProp.getCreatedDate());
					staticHistoryEntity.setModifiedBy(staticProp.getModifiedBy());
					staticHistoryEntity.setUpdatedDate(staticProp.getUpdatedDate());
					staticHistoryEntity.setOperation(staticProp.getOperation());

					cacheClearTask.removeStaticPropertyDetails();
					historyRepository.save(staticHistoryEntity);

					staticPropertyRepository.deleteByIdAndVersionNoAndAuthorizedStatus(staticProp.getId(),
							staticProp.getVersionNo(), ApplicationConstants.REJECT_STATUS);

					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Static Property rejected successfully...!\"}",
							HttpStatus.OK);

				} catch (Exception e) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to reject Static Property...!\"}",
							HttpStatus.BAD_REQUEST);

				}
			} else if (staticProp.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {

				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Static Property already authorized.!\"}",
						new HttpHeaders(), HttpStatus.BAD_REQUEST);
			} else {
				try {
					authStatusRowPresent = staticPropertyRepository.findByIdAndAuthorizedStatus(request.getId(),
							ApplicationConstants.AUTH_STATUS);

				} catch (Exception ex1) {
					logger.error("Exception in findByIdAndAuthorizedStatus()", ex1);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Unable to fetch the Static Property, please contact team...!\"}",
							HttpStatus.BAD_REQUEST);
				}

				staticProp.setAuthorizedBy(request.getUserId());
				staticProp.setAuthorizedDate(new Date());
				staticProp.setAuthorizedStatus(ApplicationConstants.AUTH_STATUS);
				staticProp.setModifiedBy(request.getUserId());
				staticProp.setUpdatedDate(new Date());

				if (authStatusRowPresent == null) {
					try {
						cacheClearTask.removeStaticPropertyDetails();
						staticPropertyRepository.save(staticProp);

						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Static Property authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex4) {
						logger.error("Unable to save user", ex4);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"Static Property failed to save..!\"}",
								new HttpHeaders(), HttpStatus.BAD_REQUEST);

					}
				} else {
					TransactionStatus transactionStatus = null;
					try {
						DefaultTransactionDefinition def = new DefaultTransactionDefinition();
						def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
						transactionStatus = transactionManager.getTransaction(def);

						StaticPropertyHistoryEntity staticHistoryEntity = new StaticPropertyHistoryEntity();
						staticHistoryEntity.setId(authStatusRowPresent.getId());
						staticHistoryEntity.setPrptyName(authStatusRowPresent.getPrptyName());
						staticHistoryEntity.setPrptyValue(authStatusRowPresent.getPrptyValue());
						staticHistoryEntity.setModifiedBy(authStatusRowPresent.getModifiedBy());
						staticHistoryEntity.setUpdatedDate(authStatusRowPresent.getUpdatedDate());
						staticHistoryEntity.setAuthorizedBy(authStatusRowPresent.getAuthorizedBy());
						staticHistoryEntity.setAuthorizedDate(authStatusRowPresent.getAuthorizedDate());
						staticHistoryEntity.setAuthorizedStatus(authStatusRowPresent.getAuthorizedStatus());
						staticHistoryEntity.setVersionNo(authStatusRowPresent.getVersionNo());
						staticHistoryEntity.setCreatedBy(authStatusRowPresent.getCreatedBy());
						staticHistoryEntity.setCreatedDate(authStatusRowPresent.getCreatedDate());
						staticHistoryEntity.setOperation(authStatusRowPresent.getOperation());
						try {
							staticProp.setModifiedBy(staticProp.getModifiedBy());
							staticProp.setUpdatedDate(staticProp.getUpdatedDate());
							staticPropertyRepository.save(staticProp);

							cacheClearTask.removeStaticPropertyDetails();
							staticPropertyRepository.deleteByIdAndVersionNoAndAuthorizedStatus(
									authStatusRowPresent.getId(), authStatusRowPresent.getVersionNo(),
									ApplicationConstants.AUTH_STATUS);
							if ("D".equalsIgnoreCase( staticProp.getOperation() )) {
								staticPropertyRepository.deleteByIdAndVersionNoAndAuthorizedStatus(
										authStatusRowPresent.getId(), authStatusRowPresent.getVersionNo() + 1,
										ApplicationConstants.AUTH_STATUS);
							}

							cacheClearTask.removeStaticPropertyDetails();
							historyRepository.save(staticHistoryEntity);

							transactionManager.commit(transactionStatus);
						} catch (Exception e) {
							e.printStackTrace();
						}
						return new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Static Property authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex2) {
						if (transactionStatus != null) {
							transactionManager.rollback(transactionStatus);
						}
						logger.error("Unable to save holiday", ex2);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Static Property authorized Successfully..!\"}",
								HttpStatus.OK);

					}
				}
			}
		} else {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Static Property not found..!\"}",
					HttpStatus.BAD_REQUEST);
		}
		return resp;
	}

	public StaticPropertyEntity findById(int id, int versionNo) throws RecordNotFoundException {
		StaticPropertyEntity userData = null;
		try {
			cacheClearTask.removeBasicAuthDetailsFromCache();
			userData = staticPropertyRepository.findByIdAndVersionNo(id, versionNo);
		} catch (Exception e) {
			e.printStackTrace();
		}
		if (userData == null) {
			throw new RecordNotFoundException("No record found : " + id);
		}
		return userData;
	}

	public void exportStaticPropExcel(HttpServletResponse response) {
		logger.info("*****StaticPropertyService.exportStaticPropExcel*****");

		List<Object[]> loginUsers = staticPropertyRepository.getAllStaticPropData();

		response.setContentType("application/vnd.ms-excel");
		response.setHeader("Content-Disposition", "attachment; filename=Static_Property_Report.xlsx");
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			XSSFSheet sheet = workbook.createSheet("Static Property");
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
			headerRow.createCell(1).setCellValue("ID");
			headerRow.createCell(2).setCellValue("Property Name");
			headerRow.createCell(3).setCellValue("Property Value");
			headerRow.createCell(4).setCellValue("Created Date");
			headerRow.createCell(5).setCellValue("Created By");
			headerRow.createCell(6).setCellValue("Updated Date");
			headerRow.createCell(7).setCellValue("Modified By");
			headerRow.createCell(8).setCellValue("Version No");
			headerRow.createCell(9).setCellValue("Authorized By");
			headerRow.createCell(10).setCellValue("Authorized Date");
			headerRow.createCell(11).setCellValue("Authorized Status");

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
				dataRow.getCell(4).setCellStyle(dateCellStyle);
				dataRow.createCell(5).setCellValue(loginUser[11] != null ? loginUser[11].toString() : "");
				dataRow.createCell(6).setCellValue(loginUser[5] != null ? loginUser[5].toString() : "");
				dataRow.getCell(6).setCellStyle(dateCellStyle);
				dataRow.createCell(7).setCellValue(loginUser[12] != null ? loginUser[12].toString() : "");
				dataRow.createCell(8).setCellValue(loginUser[7] != null ? loginUser[7].toString() : "");
				dataRow.createCell(9).setCellValue(loginUser[13] != null ? loginUser[13].toString() : "");
				dataRow.createCell(10).setCellValue(loginUser[9] != null ? loginUser[9].toString() : "");
				dataRow.getCell(10).setCellStyle(dateCellStyle);
				dataRow.createCell(11).setCellValue(loginUser[10] != null ? loginUser[10].toString() : "");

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
			throw new RuntimeException("Unable to export Static Property to Excel", e);
		}
	}
	
	public Map<String, String> findAllStaticProperties()
	{
		Map<String, String> staticPropertyMap = new HashMap<>();
		try {

			List<Object[]> results = staticPropertyRepository.fetchPropertyDetails();
			Iterator itr = results.iterator();
			while (itr.hasNext()) {

				Object result[] = (Object[]) itr.next();
				staticPropertyMap.put((result[0] != null ? (String) result[0] : null), (result[1] != null ? (String) result[1] : null));

			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
		return staticPropertyMap;
	}
}
