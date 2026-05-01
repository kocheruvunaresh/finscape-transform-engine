package com.finscape.configurator.controller;

import java.io.File;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.service.API;
import com.finscape.configurator.service.Json2JsonServiceDefinitionService;
import com.finscape.configurator.service.ServiceDefinitionService;
import com.finscape.commonlib.dto.OperationDTO;
import com.finscape.commonlib.dto.ServiceDefinitionListDTO;
import com.finscape.commonlib.model.APIGroup;
import com.finscape.commonlib.model.AvailableAPIs;
import com.finscape.commonlib.model.Category;
import com.finscape.commonlib.model.ChannelOperation;
import com.finscape.commonlib.model.ClassMetadata;
import com.finscape.commonlib.model.ClassType;
import com.finscape.commonlib.model.EmailAdapterEntity;
import com.finscape.commonlib.model.FieldList;
import com.finscape.commonlib.model.Json2JsonServiceDefinition;
import com.finscape.commonlib.model.Operation;
import com.finscape.commonlib.model.OrchestrationEntity;
import com.finscape.commonlib.model.ServiceDefinition;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.repository.OperationRepository;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;
import com.finscape.commonlib.request.CloningOperationRequest;
import com.finscape.commonlib.request.CloningServiceRequest;
import com.finscape.commonlib.request.EnableDRRequest;
import com.finscape.commonlib.request.ImportServiceRequest;
import com.finscape.commonlib.request.OrchestrationRequest;
import com.finscape.commonlib.request.SwiftAdapterRequest;

@RestController
@RequestMapping("/services")
@CrossOrigin
public class ServiceDefinitionController {

	static Logger logger = LoggerFactory.getLogger(ServiceDefinitionController.class);

	@Autowired
	ServiceDefinitionService service;

	@Autowired
	Json2JsonServiceDefinitionService json2jsonService;

	@Autowired
	Environment env;

	@Autowired
	ServiceDefinitionRepository repository;

	@Autowired
	OperationRepository operationRepository;

	@GetMapping("/list/{pageNo}/{pageSize}")
	public ResponseEntity<Object> getAllServicesPagination(@PathVariable int pageNo,
			@PathVariable int pageSize) {
		Page<ServiceDefinitionListDTO> pageResult = service.getAllServicesPagination(pageNo, pageSize);
		Map<String, Object> response = new HashMap<>();
		response.put("content", pageResult.stream());
		response.put("currentPage", pageResult.getNumber());
		response.put("totalItems", pageResult.getTotalElements());
		response.put("totalPages", pageResult.getTotalPages());
		return new ResponseEntity<Object>(response, HttpStatus.OK);
	}
	
	@GetMapping
	public ResponseEntity<List<ServiceDefinitionListDTO>> getAllServices() {
		List<ServiceDefinitionListDTO> list = service.getAllServices();
		return new ResponseEntity<List<ServiceDefinitionListDTO>>(list, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/search/name/{name}")
	public ResponseEntity<List<ServiceDefinition>> searchByName(@PathVariable("name") String name) {
		List<ServiceDefinition> list = service.searchByName(name);
		return new ResponseEntity<List<ServiceDefinition>>(list, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/search/type/{type}")
	public ResponseEntity<List<ServiceDefinition>> searchByType(@PathVariable("type") ServiceType serviceType) {
		List<ServiceDefinition> list = service.searchByServiceType(serviceType);
		return new ResponseEntity<List<ServiceDefinition>>(list, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/search/name/{name}/type/{type}")
	public ResponseEntity<List<ServiceDefinition>> searchByName(@PathVariable("name") String name,
			@PathVariable("type") ServiceType serviceType) {
		List<ServiceDefinition> list = service.searchByNameAndServiceType(name, serviceType);
		return new ResponseEntity<List<ServiceDefinition>>(list, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/{id}/export")
	public ResponseEntity<Resource> exportService(@PathVariable("id") String serviceID, HttpServletRequest request) {
		String fileName = null;
		try {
			Map<String, Resource> downloadDetails = service.exportService(serviceID, fileName);
			Iterator<String> iterator = downloadDetails.keySet().iterator();
			while (iterator.hasNext()) {
				fileName = iterator.next();
			}
			String contentType = "application/octet-stream";

			ServiceDefinition service = repository.getOne(serviceID);
			if (service != null && fileName.contains(service.getName())) {
				String downloadFile = env.getProperty("applicationJarFileLocation") + File.separator + fileName;
				return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType))
						.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
						.body(new FileSystemResource(downloadFile));
			}
		} catch (Exception e) {
			e.printStackTrace();
//			return new ResponseEntity<String>(e.getMessage(), new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		return null;// new ResponseEntity<String>("{\"status\": \"success\", \"fileName\": \"" +
					// fileName + "\"}", new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/{id}/exportAPI")
	public ResponseEntity<Resource> exportAPI(@PathVariable("id") String operationID, HttpServletRequest request) {
		String fileName = null;
		try {
			Map<String, Resource> downloadDetails = service.exportAPI(operationID, fileName);
			Iterator<String> iterator = downloadDetails.keySet().iterator();
			while (iterator.hasNext()) {
				fileName = iterator.next();
			}
			String contentType = "application/octet-stream";
			// Operation operation = operationRepository.getOne(operationID);
			// ServiceDefinition service =
			// repository.getOne(operation.getServicedefinition_serviceid());

			if (fileName != null && fileName.length() > 0) {
				String downloadFile = env.getProperty("applicationJarFileLocation") + File.separator + fileName;
				return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType))
						.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
						.body(new FileSystemResource(downloadFile));
			}
		} catch (Exception e) {
			e.printStackTrace();
//			return new ResponseEntity<String>(e.getMessage(), new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		return null;// new ResponseEntity<String>("{\"status\": \"success\", \"fileName\": \"" +
					// fileName + "\"}", new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping(value = "/{id}/{fileName}", produces = "application/zip")
	public Resource getFileFromFileSystem(@PathVariable("id") String serviceID,
			@PathVariable("fileName") String fileName, HttpServletResponse response) {
		return service.getFileFromFileSystem(serviceID, fileName, response);
	}

	@PostMapping(value = "/importService", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<String> importService(@Valid @ModelAttribute ImportServiceRequest request) {
		try {
			service.importService(request);
		} catch (Exception e) {
			return new ResponseEntity<String>(e.getMessage(), new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		return new ResponseEntity<String>("{\"success\":\"Imported Successfully..!\"}", new HttpHeaders(),
				HttpStatus.OK);
	}

	@PostMapping(value = "/importAPI", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<String> importAPI(@Valid @ModelAttribute ImportServiceRequest request) {
		try {
			logger.info("Import API Started..!");
			service.importAPI(request);
			logger.info("API Imported Successfully..!");
		} catch (Exception e) {
			return new ResponseEntity<String>(e.getMessage(), new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		return new ResponseEntity<String>("{\"success\":\"API Imported Successfully..!\"}", new HttpHeaders(),
				HttpStatus.OK);
	}

	@GetMapping("/{id}")
	public ResponseEntity<ServiceDefinition> getServiceById(@PathVariable("id") String id)
			throws RecordNotFoundException {
		ServiceDefinition entity = service.getServiceDefinition(id);
		return new ResponseEntity<ServiceDefinition>(entity, new HttpHeaders(), HttpStatus.OK);
	}

	@PostMapping
	public ResponseEntity<String> createOrUpdate(@RequestBody ServiceDefinition serviceDef)
			throws RecordNotFoundException {
		if (serviceDef.getServiceID() == null || serviceDef.getServiceID().isEmpty()) {
			serviceDef.setServiceID(UUID.randomUUID().toString());
		}
		try {
			ServiceDefinition retServiceDef = service.createOrUpdate(serviceDef);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(retServiceDef), new HttpHeaders(),
					HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping("/json2json")
	public ResponseEntity<String> createOrUpdateJToJ(
			@RequestParam(value = "sourceRequestFile", required = false) MultipartFile sourceRequestFile,
			@RequestParam(value = "destinationRequestFile", required = false) MultipartFile destinationRequestFile,
			@RequestParam(value = "sourceResponseFile", required = false) MultipartFile sourceResponseFile,
			@RequestParam(value = "destinationResponseFile", required = false) MultipartFile destinationResponseFile,
			@RequestParam(value = "operation", required = false) String operation,
			@RequestParam(value = "prePostSetdata", required = false) String prePostSetdata)
			throws RecordNotFoundException {
		try {
			Json2JsonServiceDefinition serviceDef = new ObjectMapper().readValue(operation,
					Json2JsonServiceDefinition.class);
			serviceDef.setPrePostSetdata(prePostSetdata);
			Map<String, ClassMetadata> classMap = json2jsonService.createOrUpdate(serviceDef, sourceRequestFile,
					destinationRequestFile, sourceResponseFile, destinationResponseFile);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(classMap), new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (e.getCause() instanceof ConstraintViolationException) {
				errorMessage = "ERROR: duplicate key value violates unique constraint";
			}

			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping("/updateService")
	public ResponseEntity<String> updateService(@RequestBody ServiceDefinition serviceDef)
			throws RecordNotFoundException {
		ServiceDefinition updated = service.updateService(serviceDef);
		return new ResponseEntity<String>(updated.getServiceID(), new HttpHeaders(), HttpStatus.OK);
	}

	@DeleteMapping("/{id}")
	public HttpStatus deleteById(@PathVariable("id") String id) throws RecordNotFoundException {
		service.delete(id);
		return HttpStatus.OK;
	}

	@DeleteMapping("/operation/{id}")
	public HttpStatus deleteOperationById(@PathVariable("id") String id) throws RecordNotFoundException {
		service.deleteOperation(id);
		return HttpStatus.OK;
	}

	@GetMapping("/{id}/listOperations")
	public ResponseEntity<Set<Operation>> getOperations(@PathVariable("id") String id) throws RecordNotFoundException {
		Set<Operation> operations = service.getOperations(id);
		return new ResponseEntity<Set<Operation>>(operations, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/allOperations")
	public ResponseEntity<Set<ChannelOperation>> getAllOperations() throws RecordNotFoundException {
		Set<ChannelOperation> operations = service.getAllOperations();
		return new ResponseEntity<Set<ChannelOperation>>(operations, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/{id}/classMetadata/{classId}/listFields")
	public ResponseEntity<Set<FieldList>> getFieldList(@PathVariable("id") String id,
			@PathVariable("classId") String classMetadataID) throws RecordNotFoundException {
		Set<FieldList> fieldList = service.getFieldList(id, classMetadataID);
		return new ResponseEntity<Set<FieldList>>(fieldList, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/{id}/operation/{operationId}/listRequestMapClasses")
	public ResponseEntity<List<String>> getRequestMapClasses(@PathVariable("id") String id,
			@PathVariable("operationId") String operationID) throws RecordNotFoundException {
		List<String> fieldList = service.getMapClasses(id, operationID, ClassType.Request.getType());
		return new ResponseEntity<List<String>>(fieldList, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/{id}/operation/{operationId}/listResponseMapClasses")
	public ResponseEntity<List<String>> getResponseMapClasses(@PathVariable("id") String id,
			@PathVariable("operationId") String operationID) throws RecordNotFoundException {
		List<String> fieldList = service.getMapClasses(id, operationID, ClassType.Response.getType());
		return new ResponseEntity<List<String>>(fieldList, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/operation/{id}")
	public ResponseEntity<OperationDTO> getOperation(@PathVariable("id") String id) throws RecordNotFoundException {
		OperationDTO operation = service.getOperation(id);
		return new ResponseEntity<OperationDTO>(operation, new HttpHeaders(), HttpStatus.OK);
	}

	@PostMapping(value = "/{serviceId}/operation/{serviceType}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<Map<String, ClassMetadata>> updateOperation(
			@RequestParam(value = "requestJSONDestinationFile", required = false) MultipartFile requestJSONDestinationFile,
			@RequestParam(value = "requestJSONFile", required = false) MultipartFile requestJSONFile,
			@RequestParam(value = "responseJSONFile", required = false) MultipartFile responseJSONFile,
			@RequestParam(value = "sourceRequestFile", required = false) MultipartFile sourceRequestFile,
			@RequestParam(value = "destinationRequestFile", required = false) MultipartFile destinationRequestFile,
			@RequestParam(value = "sourceResponseFile", required = false) MultipartFile sourceResponseFile,
			@RequestParam(value = "destinationResponseFile", required = false) MultipartFile destinationResponseFile,
			@RequestParam(value = "operation", required = true) String operation, @PathVariable("serviceId") String serviceID,
			@PathVariable("serviceType") String serviceType,
			@RequestParam(value = "prePostSetdata", required = false) String prePostSetdata)
			throws RecordNotFoundException {
		Operation operationObj = null;

		if ("JSON2DB".equals(serviceType)) {

			try {

				ObjectMapper objectMapper = new ObjectMapper();
				objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
				operationObj = objectMapper.readValue(operation, Operation.class);

				operationObj.setPrePostSetdata(prePostSetdata);

				if (operationObj.getAppOperationName() == null || operationObj.getAppOperationName().length() == 0) {
					operationObj.setAppOperationName(operationObj.getApiName());
				}
			} catch (JsonProcessingException e) {
				e.printStackTrace();
			}

			Map<String, ClassMetadata> classMap = service.createDBOperation(operationObj, serviceID, sourceRequestFile,
					destinationRequestFile, sourceResponseFile, destinationResponseFile);
			return new ResponseEntity<Map<String, ClassMetadata>>(classMap, new HttpHeaders(), HttpStatus.OK);
		} else if ("JSON2XML".equals(serviceType)) {

			try {
				ObjectMapper objectMapper = new ObjectMapper();
				objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
				operationObj = objectMapper.readValue(operation, Operation.class);
				operationObj.setPrePostSetdata(prePostSetdata);
			} catch (JsonProcessingException e) {
				e.printStackTrace();
			}

			Map<String, ClassMetadata> classMap = service.createOperation(operationObj, serviceID, sourceRequestFile,
					destinationRequestFile, sourceResponseFile, destinationResponseFile);
			return new ResponseEntity<Map<String, ClassMetadata>>(classMap, new HttpHeaders(), HttpStatus.OK);
		} else if ("JSON2ISO".equals(serviceType)) {

			try {
				ObjectMapper objectMapper = new ObjectMapper();
				objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
				operationObj = objectMapper.readValue(operation, Operation.class);
				operationObj.setPrePostSetdata(prePostSetdata);
			} catch (JsonProcessingException e) {
				e.printStackTrace();
			}

			Map<String, ClassMetadata> classMap = service.createOperation(operationObj, serviceID, sourceRequestFile,
					destinationRequestFile, sourceResponseFile, destinationResponseFile);
			return new ResponseEntity<Map<String, ClassMetadata>>(classMap, new HttpHeaders(), HttpStatus.OK);
		} else {
			try {
				ObjectMapper objectMapper = new ObjectMapper();
				objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
				operationObj = objectMapper.readValue(operation, Operation.class);
			} catch (JsonProcessingException e) {
				e.printStackTrace();
			}

			Map<String, ClassMetadata> classMap = service.updateOperation(operationObj, serviceID, requestJSONFile,
					responseJSONFile);
			if ("JSON2ISO".equals(serviceType)) {
				ClassMetadata classmetadata = new ClassMetadata();
				classmetadata.setAdditionalProperty("OperationId", operationObj.getOperationId());
				classMap.put("OperationMetadata", classmetadata);
			}
			return new ResponseEntity<Map<String, ClassMetadata>>(classMap, new HttpHeaders(), HttpStatus.OK);
		}
	}

	@PostMapping("/{id}/classMetadata/{metadataID}")
	public ResponseEntity<String> updateClassMetadata(@RequestBody ClassMetadata classMetadata,
			@PathVariable("id") String serviceID, @PathVariable("metadataID") String metadataID)
			throws RecordNotFoundException {
		classMetadata.setMetadataID(metadataID);
		service.updateClassMetadata(classMetadata, serviceID);
		return new ResponseEntity<String>("{\"status\": \"success\"}", new HttpHeaders(), HttpStatus.OK);
	}

	@PostMapping("/{id}/field/{fieldId}")
	public ResponseEntity<String> updateField(@RequestBody FieldList field, @PathVariable("id") String serviceID,
			@PathVariable("fieldId") String fieldID) throws RecordNotFoundException {
		field.setID(fieldID);
		service.updateField(field, serviceID);
		return new ResponseEntity<String>("{\"status\": \"success\"}", new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/{id}/operation/{operationId}/classMetadata/{className}/listMapFields")
	public ResponseEntity<List<String>> getMapFields(@PathVariable("id") String serviceID,
			@PathVariable("operationId") String operationID, @PathVariable("className") String className)
			throws RecordNotFoundException {
		List<String> mapFieldList = service.listMapFields(serviceID, operationID, className);
		return new ResponseEntity<List<String>>(mapFieldList, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/{id}/operation/{operationId}/getClassMetadatas")
	public ResponseEntity<Map<String, ClassMetadata>> getClassMetadatas(@PathVariable("id") String serviceID,
			@PathVariable("operationId") String operationID) throws RecordNotFoundException {
		Map<String, ClassMetadata> clsMetadatas = service.getClassMetadatas(serviceID, operationID);
		return new ResponseEntity<Map<String, ClassMetadata>>(clsMetadatas, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("availableAPIs/{channelName}")
	public ResponseEntity<AvailableAPIs> getAvailableAPIs(@PathVariable("channelName") String channelName) {
		AvailableAPIs availableAPIs = service.getApiOperations(channelName);
		return new ResponseEntity<AvailableAPIs>(availableAPIs, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("getGroup/{channelId}")
	public ResponseEntity<List<APIGroup>> getGroups(@PathVariable("channelId") String channelId) {
		List<APIGroup> groups = service.getGroups(channelId);
		return new ResponseEntity<List<APIGroup>>(groups, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("getCategories/{channelId}")
	public ResponseEntity<List<Category>> getCategories(@PathVariable("channelId") String channelId) {
		List<Category> categories = service.getCategories(channelId);
		return new ResponseEntity<List<Category>>(categories, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("getApis/{channelId}")
	public ResponseEntity<API> getApis(@PathVariable("channelId") String channelId) {
		API api = service.getAPIs(channelId);
		return new ResponseEntity<API>(api, new HttpHeaders(), HttpStatus.OK);
	}

	@PostMapping("/{id}/operation/{operationId}/updateResponseMapping")
	public ResponseEntity<Object> updateResponseMapping(@PathVariable("id") String serviceId,
			@PathVariable("operationId") String operationId, @RequestBody String responseMapping)
			throws RecordNotFoundException {
		Map<String, ClassMetadata> classMap = service.updateOperationResponseMapping(serviceId, operationId,
				responseMapping);
		return new ResponseEntity<Object>(classMap, new HttpHeaders(), HttpStatus.OK);
	}

	@PostMapping("/{id}/operation/{operationId}/updateRequestMapping")
	public ResponseEntity<Object> updateRequestMapping(@PathVariable("id") String serviceId,
			@PathVariable("operationId") String operationId, @RequestBody String requestMapping)
			throws RecordNotFoundException {
		Map<String, ClassMetadata> classMap = service.updateOperationRequestMapping(serviceId, operationId,
				requestMapping);
		return new ResponseEntity<Object>(classMap, new HttpHeaders(), HttpStatus.OK);
	}

	@DeleteMapping(value = "/deleteOrchestration/{operationId}/{orchOperationId}/{apiSequence}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<String> deleteOrchestration(@PathVariable("operationId") String operationId,
			@PathVariable("orchOperationId") String orchOperationId, @PathVariable("apiSequence") int apiSequence)
			throws RecordNotFoundException {

		try {
			json2jsonService.deleteOrchestration(operationId, orchOperationId, apiSequence);
			return new ResponseEntity<String>("{\"status\": \"success\", \"message\":\"Data deleted successfully.\"}",
					new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"Invalid data.\"}",
					new HttpHeaders(), HttpStatus.BAD_REQUEST);
		}
	}

	@PostMapping(value = "/orchestration", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<String> orchestration(@RequestBody OrchestrationRequest orchestrationRequest)
			throws RecordNotFoundException {
		try {
			Map<String, OrchestrationRequest> classMap = json2jsonService
					.createOrUpdateOrchestration(orchestrationRequest);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(classMap), new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (e.getCause() instanceof ConstraintViolationException) {
				errorMessage = "ERROR: duplicate key value violates unique constraint";
			}

			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping(value = "/orchestrationProcess", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<String> orchestrationNew(
			@RequestParam(value = "prePostSetlogic", required = false) String prePostSetlogic,
			@RequestParam(value = "orchestrationRequest", required = true) String orchestrationRequest)
			throws RecordNotFoundException {
		OrchestrationEntity operationObj = null;

		try {
			operationObj = new ObjectMapper().readValue(orchestrationRequest, OrchestrationEntity.class);
			if (prePostSetlogic != null && prePostSetlogic.length() > 0) {
				operationObj.setPrePostSetlogic(prePostSetlogic);
			}
			Map<String, OrchestrationEntity> classMap = json2jsonService.createOrUpdateOrchestrationNew(operationObj);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(classMap), new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (e.getCause() instanceof ConstraintViolationException) {
				errorMessage = "ERROR: duplicate key value violates unique constraint";
			}

			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping(value = "/enableDR", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> enableDRServers(@RequestBody EnableDRRequest request) throws RecordNotFoundException {

		try {
			String message = "Enabled DR servers successfully..!";
			if ("N".equals(request.getStatus())) {
				message = "Disabled DR servers successfully..!";
			}
			json2jsonService.enableDRServers(request);
			return new ResponseEntity<Object>("{\"status\": \"SUCCESS\", \"message\":\"" + message + "\"}",
					new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<Object>("{\"status\": \"FAIL\", \"message\":\"" + e.getMessage() + "\"}",
					new HttpHeaders(), HttpStatus.OK);
		}
	}

	@GetMapping(value = "/getSwagger/{adapterType}/{operationId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<String> getSwagger(@PathVariable("adapterType") String adapterType,
			@PathVariable("operationId") String operationId) {
		String api = service.createSwaggerTest(adapterType, operationId);
		return new ResponseEntity<String>(api, HttpStatus.OK);
	}

	@PostMapping(value = "/emailAdapter", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<String> saveEmailAdapter(@RequestBody EmailAdapterEntity emailAdapterRequest,
			@RequestParam(value = "emailSmsBodyFileName", required = false) MultipartFile emailSmsBodyFileName)
			throws RecordNotFoundException {
		try {

			Map<String, EmailAdapterEntity> classMap = json2jsonService.createEmailAdapter(emailAdapterRequest,
					emailSmsBodyFileName);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(classMap), new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (e.getCause() instanceof ConstraintViolationException) {
				errorMessage = "ERROR: duplicate key value violates unique constraint";
			}

			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping(value = "/notificationAPI", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<String> notificationAPI(
			@RequestParam(value = "emailSmsBodyFileName", required = false) MultipartFile emailSmsBodyFileName,
			@RequestParam(value = "notificationRequest", required = true) String notificationRequest)
			throws RecordNotFoundException {
		try {
			ObjectMapper objectMapper = new ObjectMapper();
			objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
			EmailAdapterEntity emailAdapterEntity = objectMapper.readValue(notificationRequest,
					EmailAdapterEntity.class);
			if (emailSmsBodyFileName != null && !emailSmsBodyFileName.isEmpty())
				emailAdapterEntity.setEmailSmsBodyFilename(emailSmsBodyFileName.getOriginalFilename());
			Map<String, EmailAdapterEntity> classMap = json2jsonService.createEmailAdapter(emailAdapterEntity,
					emailSmsBodyFileName);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(classMap), new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (e.getCause() instanceof ConstraintViolationException) {
				errorMessage = "ERROR: duplicate key value violates unique constraint";
			}

			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping("/cloneService")
	public ResponseEntity<String> clone(@RequestBody CloningServiceRequest serviceDef) throws RecordNotFoundException {
		HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "application/json");
		try {
			ServiceDefinition retServiceDef = service.cloningService(serviceDef);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(retServiceDef), headers, HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					headers, HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping("/cloneOperation")
	public ResponseEntity<String> cloneOperation(@RequestBody CloningOperationRequest req)
			throws RecordNotFoundException {
		HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "application/json");
		try {
			Operation retOperationData = service.cloningOperation(req);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(retOperationData), headers, HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					headers, HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	@GetMapping(value = "/swiftStaticData", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<String> swiftStaticData()
			throws RecordNotFoundException {
		try {

			LinkedHashMap<String, String> swiftTypes = new LinkedHashMap<>();
			swiftTypes.put("MT", "MT");
			swiftTypes.put("PACS", "PACS");

			LinkedHashMap<String, String> mtTypes = new LinkedHashMap<>();
			mtTypes.put("MT_103", "MT_103");
			mtTypes.put("MT_196", "MT_196");
			mtTypes.put("MT_192", "MT_192");

			LinkedHashMap<String, String> mxTypes = new LinkedHashMap<>();
			mxTypes.put("camt029", "camt029");
			mxTypes.put("pacs008", "pacs008");
			mxTypes.put("camt056", "camt056");

			Map<String, LinkedHashMap<String, String>> classMap = new HashMap<String, LinkedHashMap<String, String>>();
			ObjectMapper objMapper = new ObjectMapper();

			classMap.put("swiftTypes", swiftTypes);
			classMap.put("mxTypes", mxTypes);
			classMap.put("mtTypes", mtTypes);

			return new ResponseEntity<String>(objMapper.writeValueAsString(classMap), new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();

			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping(value = "/swiftadapter", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<String> createSwiftadapter(@RequestBody SwiftAdapterRequest req)
			throws RecordNotFoundException {
		try {
		 
			Map<String, ClassMetadata> classMap = service.createSwiftAdapter(req);
			ObjectMapper objMapper = new ObjectMapper();
			return new ResponseEntity<String>(objMapper.writeValueAsString(classMap), new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (e.getCause() instanceof ConstraintViolationException) {
				errorMessage = "ERROR: duplicate key value violates unique constraint";
			}

			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	
}