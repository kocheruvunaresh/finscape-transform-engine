package com.finscape.configurator.controller;

import java.io.IOException;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.service.BillerMaintenanceService;
import com.finscape.commonlib.model.BillerMaintenanceEntity;
import com.finscape.commonlib.request.BillerMaintenanceRequest;
import com.finscape.commonlib.request.BillerMaintenanceSearch;
import com.finscape.commonlib.request.BillerMaintenanceStatusRequest;

@RestController
@RequestMapping("/billerMaintenance")
@CrossOrigin
public class BillerMaintenanceController {

	@Autowired
	BillerMaintenanceService billerMaintenanceService;

	@PostMapping(value = "/add", consumes = "multipart/form-data")
	public ResponseEntity<Object> addBM(@RequestParam(value = "billerData", required = true) String billerData,
			@RequestParam(value = "billerMoreDetails", required = false) String billerMoreDetails,
			@RequestParam(value = "schedulerTimeDetails", required = false) String schedulerTimeDetails)
			throws RecordNotFoundException, JsonMappingException, JsonProcessingException {
		BillerMaintenanceRequest operationObj = null;

		ObjectMapper objectMapper = new ObjectMapper();
		objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
		operationObj = objectMapper.readValue(billerData, BillerMaintenanceRequest.class);
		if (billerMoreDetails != null && billerMoreDetails.length() > 0) {
			operationObj.setBillerMoreDetails(billerMoreDetails);
		}
		if (schedulerTimeDetails != null && schedulerTimeDetails.length() > 0) {
			operationObj.setSchedulerTimeDetails( schedulerTimeDetails);
		}
		return billerMaintenanceService.addBM(operationObj);
	}

	@GetMapping(value = "/findById/{id}/{versionNo}", produces = "application/json")
	public BillerMaintenanceEntity findById(@PathVariable("id") Long id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		return billerMaintenanceService.findById(id, versionNo);
	}

	@GetMapping(value = "/getAll", produces = "application/json")
	public Map<String, Object> findAll(@ModelAttribute BillerMaintenanceSearch search) {
		Pageable paging = PageRequest.of(search.getPage(), search.getSize());
		return billerMaintenanceService.findAll(search, paging);
	}

	@DeleteMapping("/{id}/{versionNo}")
	public HttpStatus deleteById(@PathVariable("id") Long id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		billerMaintenanceService.deleteBM(id, versionNo);
		return HttpStatus.OK;
	}

	@PutMapping(value = "/update", consumes = "multipart/form-data")
	public ResponseEntity<Object> updateBM(@RequestParam(value = "billerData", required = true) String billerData,
			@RequestParam(value = "billerMoreDetails", required = false) String billerMoreDetails,
			@RequestParam(value = "schedulerTimeDetails", required = false) String schedulerTimeDetails)
			throws RecordNotFoundException, JsonMappingException, JsonProcessingException {
		BillerMaintenanceRequest operationObj = null;
		ObjectMapper objectMapper = new ObjectMapper();
		objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
		operationObj = objectMapper.readValue(billerData, BillerMaintenanceRequest.class);
		if (billerMoreDetails != null && billerMoreDetails.length() > 0) {
			operationObj.setBillerMoreDetails(billerMoreDetails);
		}
		if (schedulerTimeDetails != null && schedulerTimeDetails.length() > 0) {
			operationObj.setSchedulerTimeDetails( schedulerTimeDetails);
		}
		return billerMaintenanceService.updateBM(operationObj);
	}

	@PostMapping(value = "/authorize", produces = "application/json")
	public ResponseEntity<Object> authorizeBiller(@RequestBody BillerMaintenanceRequest request) {
		return billerMaintenanceService.authorizeBiller(request);
	}

	@GetMapping(value = "/download")
	public void exportBillerExcel(HttpServletResponse response) throws IOException {
		billerMaintenanceService.exportBillerExcel(response);
	}
	
	 @PostMapping(value = "/updateActiveStatus")
	 public ResponseEntity<Object> updateActiveStatus(@RequestBody BillerMaintenanceStatusRequest request) {
	    return billerMaintenanceService.updateActiveStatus(request);
	 }
}
