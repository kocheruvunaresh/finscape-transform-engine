package com.finscape.configurator.controller;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.service.BasicAuthService;
import com.finscape.commonlib.model.BasicAuthUsersEntity;
import com.finscape.commonlib.request.BasicAuthRequest;
import com.finscape.commonlib.request.BasicAuthSearch;

@RestController
@RequestMapping("/basicAuth")
@CrossOrigin
public class BasicAuthController {

	@Autowired
	BasicAuthService basicAuthService;

	@PostMapping(value = "/add", produces = "application/json")
	public ResponseEntity<Object> addBasicAuth(@RequestBody BasicAuthRequest userRequest) throws IllegalAccessException, InvocationTargetException {
		return basicAuthService.addBasicAuth(userRequest);
	}

	@PostMapping(value = "/getAll", produces = "application/json")
	public Map<String, Object> findPaginated(@RequestBody BasicAuthSearch userSearch) {
		Pageable paging = PageRequest.of(userSearch.getPage(), userSearch.getSize());
		return basicAuthService.findPaginated(userSearch, paging);
	}

	@GetMapping(value = "/findByUserId/{id}/{versionNo}", produces = "application/json")
	public BasicAuthUsersEntity findById(@PathVariable("id") Long id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		return basicAuthService.findById(id, versionNo);
	}

	@DeleteMapping("/{userId}/{versionNo}")
	public HttpStatus deleteByUserId(@PathVariable("userId") Long userId, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		basicAuthService.deleteBasicAuth(userId, versionNo);
		return HttpStatus.OK;
	}

	@PutMapping(value = "/update", produces = "application/json")
	public ResponseEntity<Object> updateBasicAuth(@RequestBody BasicAuthRequest userRequest) throws IllegalAccessException, InvocationTargetException {
		return basicAuthService.updateBasicAuth(userRequest);
	}

	@PostMapping(value = "/authorize", produces = "application/json")
	public ResponseEntity<Object> authorizeBasicAuth(@RequestBody BasicAuthRequest request) {
		return basicAuthService.authorizeBasicAuth(request);
	}

	@GetMapping(value = "/download")
	public void exportBasicAuthExcel(HttpServletResponse response) throws IOException {
		basicAuthService.exportBasicAuthExcel(response);
	}

	@DeleteMapping("/api/{id}")
	public ResponseEntity<String> deleteBasicAuthOperation(@PathVariable("id") Integer operationId)
			throws RecordNotFoundException {
		try {
			basicAuthService.deleteBasicAuthOperation(operationId);
			return new ResponseEntity<String>("{\"status\": \"success\", \"message\":\"API mapping deleted successfully.\"}", new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"Invalid data.\"}", new HttpHeaders(), HttpStatus.BAD_REQUEST);
		}
	}

}
