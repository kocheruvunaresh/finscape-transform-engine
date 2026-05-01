package com.finscape.configurator.controller;

import java.io.IOException;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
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
import com.finscape.configurator.service.IpWhitelistService;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.request.IpWhitelistRequest;
import com.finscape.commonlib.request.IpWhitelistSearch;

@RestController
@RequestMapping("/ipWhitelist")
@CrossOrigin
public class IpWhitelistController {

	@Autowired
	private IpWhitelistService ipWhitelistService;

	@PostMapping(value = "/add", consumes = "multipart/form-data")
	public ResponseEntity<Object> addIpWhitelist(@RequestParam(value = "ipData", required = true) String ipData,
			@RequestParam(value = "ipDetails", required = true) String ipDetails) throws RecordNotFoundException {
		ResponseEntity<Object> response = null;
		try {
			IpWhitelistRequest operationObj = null;

			ObjectMapper objectMapper = new ObjectMapper();
			objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
			operationObj = objectMapper.readValue(ipData, IpWhitelistRequest.class);
			if (ipDetails != null && ipDetails.length() > 0) {
				operationObj.setIpDetails(ipDetails);
			}
			ipWhitelistService.addIpWhitelist(operationObj);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return response = new ResponseEntity<Object>(
				"{\"status\": \"success\",\"message\":\"IP Whitelistr is added successfully.\"}", new HttpHeaders(),
				HttpStatus.OK);
	}

	@GetMapping(value = "/getAll", produces = "application/json")
	public Map<String, Object> findPaginated(@ModelAttribute IpWhitelistSearch ipWhitelistSearch) {
		Pageable paging = PageRequest.of(ipWhitelistSearch.getPage(), ipWhitelistSearch.getSize());
		return ipWhitelistService.findPagination(ipWhitelistSearch, paging);
	}

	@GetMapping(value = "/findById/{id}/{versionNo}", produces = "application/json")
	public IPWhitelistEntity findById(@PathVariable("id") int id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		return ipWhitelistService.findById(id, versionNo);
	}

	@DeleteMapping("/{id}/{versionNo}")
	public HttpStatus deleteById(@PathVariable("id") int id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		ipWhitelistService.deleteIpWhitelist(id, versionNo);
		return HttpStatus.OK;
	}

	@PutMapping(value = "/update", produces = "application/json")
	public ResponseEntity<Object> updateIpWhitelist(@RequestParam(value = "ipData", required = true) String ipData,
			@RequestParam(value = "ipDetails", required = true) String ipDetails) throws RecordNotFoundException, JsonMappingException, JsonProcessingException {
		ResponseEntity<Object> response = null;
			IpWhitelistRequest operationObj = null;

			ObjectMapper objectMapper = new ObjectMapper();
			objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
			operationObj = objectMapper.readValue(ipData, IpWhitelistRequest.class);
			if (ipDetails != null && ipDetails.length() > 0) {
				operationObj.setIpDetails(ipDetails);
			}
			return ipWhitelistService.updateIpWhitelist(operationObj);
	}

	@PostMapping(value = "/authorize", produces = "application/json")
	public ResponseEntity<Object> authorizeIpWhiteList(@RequestBody IpWhitelistRequest request) {
		return ipWhitelistService.authorizeIpWhiteList(request);
	}
	
	@GetMapping(value = "/download")
	public void exportIpListExcel(HttpServletResponse response) throws IOException {
		ipWhitelistService.exportIpListExcel(response);
	}
}
