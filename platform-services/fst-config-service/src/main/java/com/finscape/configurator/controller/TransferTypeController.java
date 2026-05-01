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
import com.finscape.configurator.service.TransferTypeService;
import com.finscape.commonlib.model.TransferTypeEntity;
import com.finscape.commonlib.request.TransferTypeRequest;
import com.finscape.commonlib.request.TransferTypeSearch;
import com.finscape.commonlib.request.TransferTypeStatusRequest;

@RestController
@RequestMapping("/paymentmaintenance")
@CrossOrigin
public class TransferTypeController {

	@Autowired
	TransferTypeService paymentService;

	@PostMapping(value = "/add", produces = "application/json")
	public ResponseEntity<Object> addPayment(
			@RequestParam(value = "transferTypeDetails", required = true) String transferTypeDetails,
			@RequestParam(value = "additionalFields", required = true) String additionalFields) throws JsonMappingException, JsonProcessingException {

		TransferTypeRequest paymentRequest = null;
		ObjectMapper objectMapper = new ObjectMapper();
		objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
		paymentRequest = objectMapper.readValue(transferTypeDetails, TransferTypeRequest.class);
		if (additionalFields != null && additionalFields.length() > 0) {
			paymentRequest.setAdditionalFields(additionalFields);
		}
		return paymentService.addPayment(paymentRequest);

	}

	@GetMapping(value = "/getAll", produces = "application/json")
	public Map<String, Object> findPaginated(@ModelAttribute TransferTypeSearch paymentSearch) {
		Pageable paging = PageRequest.of(paymentSearch.getPage(), paymentSearch.getSize());
		return paymentService.findPaginated(paymentSearch, paging);
	}

	@GetMapping(value = "/findById/{id}/{versionNo}", produces = "application/json")
	public TransferTypeEntity findById(@PathVariable("id") int id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		return paymentService.findById(id, versionNo);
	}

	@DeleteMapping("/{id}/{versionNo}")
	public HttpStatus deleteById(@PathVariable("id") int id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		paymentService.deleteProperty(id, versionNo);
		return HttpStatus.OK;
	}

	@PutMapping(value = "/update", produces = "application/json")
	public ResponseEntity<Object> updatePayment(
			@RequestParam(value = "transferTypeDetails", required = true) String transferTypeDetails,
			@RequestParam(value = "additionalFields", required = true) String additionalFields)
			throws JsonMappingException, JsonProcessingException {
		TransferTypeRequest paymentRequest = null;
		ObjectMapper objectMapper = new ObjectMapper();
		objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
		paymentRequest = objectMapper.readValue(transferTypeDetails, TransferTypeRequest.class);
		if (additionalFields != null && additionalFields.length() > 0) {
			paymentRequest.setAdditionalFields(additionalFields);
		}
		return paymentService.updatePayment(paymentRequest);

	}

	@PostMapping(value = "/authorize", produces = "application/json")
	public ResponseEntity<Object> authorizePayment(@RequestBody TransferTypeRequest request) {
		return paymentService.authorizePayment(request);
	}
	
	@GetMapping(value = "/download")
	public void exportPaymentExcel(HttpServletResponse response) throws IOException {
		paymentService.exportPaymentExcel(response);
	}
	
	 @PostMapping(value = "/updateActiveStatus")
	 public ResponseEntity<Object> updateActiveStatus(@RequestBody TransferTypeStatusRequest request) {
	    return paymentService.updateActiveStatus(request);
	 }
}
