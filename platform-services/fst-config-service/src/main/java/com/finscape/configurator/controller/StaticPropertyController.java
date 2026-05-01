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
import org.springframework.web.bind.annotation.RestController;

import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.service.StaticPropertyService;
import com.finscape.commonlib.model.StaticPropertyEntity;
import com.finscape.commonlib.request.StaticPropertyRequest;
import com.finscape.commonlib.request.StaticPropertySearch;

@RestController
@RequestMapping("/staticproperty")
@CrossOrigin
public class StaticPropertyController {

	@Autowired
	StaticPropertyService propertyService;

	@PostMapping(value = "/add", produces = "application/json")
	public ResponseEntity<Object> addProperty(@RequestBody StaticPropertyRequest propertyRequest) {
		return propertyService.addProperty(propertyRequest);
	}

	@GetMapping(value = "/getAll", produces = "application/json")
	public Map<String, Object> findPaginated(@ModelAttribute StaticPropertySearch propertySearch) {
		Pageable paging = PageRequest.of(propertySearch.getPage(), propertySearch.getSize());
		return propertyService.findPaginated(propertySearch, paging);
	}

	@GetMapping(value = "/findById/{id}/{versionNo}", produces = "application/json")
	public StaticPropertyEntity findById(@PathVariable("id") int id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		return propertyService.findById(id, versionNo);
	}

	@DeleteMapping("/{id}/{versionNo}")
	public HttpStatus deleteById(@PathVariable("id") int id, @PathVariable("versionNo") int versionNo)
			throws RecordNotFoundException {
		propertyService.deleteProperty(id,versionNo);
		return HttpStatus.OK;
	}

	@PutMapping(value = "/update", produces = "application/json")
	public ResponseEntity<Object> updateProperty(@RequestBody StaticPropertyRequest propertyRequest) {
		return propertyService.updateProperty(propertyRequest);
	}

	@PostMapping(value = "/authorize", produces = "application/json")
	public ResponseEntity<Object> authorizeProperty(@RequestBody StaticPropertyRequest request) {
		return propertyService.authorizeProperty(request);
	}

	@GetMapping(value = "/download")
	public void exportStaticPropExcel(HttpServletResponse response) throws IOException {
		propertyService.exportStaticPropExcel(response);
	}

}
