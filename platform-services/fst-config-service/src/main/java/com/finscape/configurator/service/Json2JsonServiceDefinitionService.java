package com.finscape.configurator.service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.finscape.configurator.cache.CacheClearTask;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.utils.CommonUtil;
import com.finscape.configurator.utils.NullAwareBeanUtilsBean;
import com.finscape.commonlib.model.ClassMetadata;
import com.finscape.commonlib.model.EmailAdapterEntity;
import com.finscape.commonlib.model.Json2JsonServiceDefinition;
import com.finscape.commonlib.model.Operation;
import com.finscape.commonlib.model.OrchestrationEntity;
import com.finscape.commonlib.model.ServiceDefinition;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.model.StatusType;
import com.finscape.commonlib.repository.EmailAdapterRepository;
import com.finscape.commonlib.repository.Json2JsonServiceDefinitionRepository;
import com.finscape.commonlib.repository.JsonToXMLRepository;
import com.finscape.commonlib.repository.OperationMappingRepository;
import com.finscape.commonlib.repository.OperationRepository;
import com.finscape.commonlib.repository.OrchestrationRepository;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;
import com.finscape.commonlib.request.EnableDRRequest;
import com.finscape.commonlib.request.OrchestrationRequest;

@Service
public class Json2JsonServiceDefinitionService {

	static Logger logger = LoggerFactory.getLogger(Json2JsonServiceDefinitionService.class);

	@Autowired
	Json2JsonServiceDefinitionRepository repository;

	@Autowired
	JsonToXMLRepository xmlRepository;

	@Autowired
	OrchestrationRepository orchestrationRepository;

	@Autowired
	ServiceDefinitionRepository serviceRrepository;

	@Autowired
	OperationRepository operationRepository;

	@Autowired
	EmailAdapterRepository emailAdapterRepository;

	@Autowired
	OperationMappingRepository operationMappingRepository;

	@Autowired
	CacheClearTask cacheClearTask;

	@Autowired
	ServiceDefinitionService serviceDefinitionService;

	@Autowired 
	CommonUtil commonUtil;

	@Autowired
	Environment env;
	
	@Autowired
	NullAwareBeanUtilsBean nullAwareBeanUtilsBean; 

	public List<Json2JsonServiceDefinition> getAllServiceDefinitions() {
		Set<StatusType> statuses = new HashSet<StatusType>();
		statuses.add(StatusType.ACTIVE);
		statuses.add(StatusType.INACTIVE);
		List<Json2JsonServiceDefinition> serviceList = repository.findAllByStatusInOrderByNameAsc(statuses);
		if (serviceList.size() > 0) {
			return serviceList;
		} else {
			return new ArrayList<Json2JsonServiceDefinition>();
		}
	}

	public Json2JsonServiceDefinition getServiceDefinition(String serviceID) throws RecordNotFoundException {
		Optional<Json2JsonServiceDefinition> service = repository.findById(serviceID);

		if (service.isPresent()) {
			return service.get();
		} else {
			throw new RecordNotFoundException("No record found : " + serviceID);
		}
	}

	public void delete(String serviceID) throws RecordNotFoundException {
		Optional<Json2JsonServiceDefinition> service = repository.findById(serviceID);

		if (service.isPresent()) {
			Json2JsonServiceDefinition dbService = service.get();
			dbService.setStatus(StatusType.DELETED);
			repository.save(dbService);
		} else {
			throw new RecordNotFoundException("No record found : " + serviceID);
		}
	}

	public Json2JsonServiceDefinition updateService(Json2JsonServiceDefinition serviceDef) {
		Optional<Json2JsonServiceDefinition> service = repository.findById(serviceDef.getServiceId());

		if (service.isPresent()) {
			Json2JsonServiceDefinition newEntity = service.get();
			newEntity = repository.save(newEntity);
			return newEntity;
		}
		return null;
	}

	public List<Json2JsonServiceDefinition> searchByName(String name) {
		Set<StatusType> statuses = new HashSet<StatusType>();
		statuses.add(StatusType.ACTIVE);
		return repository.findByNameContainsAllIgnoreCaseAndStatusInOrderByNameAsc(name, statuses);
	}

	public Resource getFileFromFileSystem(String serviceID, String fileName, HttpServletResponse response) {
		Json2JsonServiceDefinition service = repository.getOne(serviceID);
		if (service != null && fileName.contains(service.getName())) {
			response.setContentType("application/zip;");
			response.setHeader("Content-Disposition", "attachment; filename=" + fileName);
			response.setHeader("filename", fileName);
			String downloadFile = env.getProperty("applicationJarFileLocation") + "/" + service.getName() + "/output/"
					+ fileName;
			return new FileSystemResource(downloadFile);
		}
		return null;
	}

	public Json2JsonServiceDefinition createOrUpdate(Json2JsonServiceDefinition j2jServiceDef) {
		Optional<ServiceDefinition> service = serviceRrepository.findById(j2jServiceDef.getServiceId());
		ServiceDefinition sd = null;
		if (service.isPresent())
			sd = service.get();
		else {
			sd = new ServiceDefinition();
			sd.setServiceID(j2jServiceDef.getServiceId());
		}

		if (sd.getOperations() == null) {
			sd.setOperations(new HashSet<Operation>());
		}

		Operation j2jOperation = null;
		Optional<Operation> opr = sd.getOperations().stream().filter(op -> op.getAppOperationName() != null
				&& j2jServiceDef.getName().equalsIgnoreCase(op.getAppOperationName())).findFirst();
		if (opr.isPresent()) {
			j2jOperation = opr.get();
		} else {
			j2jOperation = new Operation();
			j2jOperation.setOperationId(UUID.randomUUID().toString());
		}

		j2jOperation.setApiName(j2jServiceDef.getApiName());
		j2jOperation.setApiDescription(j2jServiceDef.getApiDescription());
		j2jOperation.setAppOperationName(j2jServiceDef.getName());
		j2jOperation.setName(j2jServiceDef.getName());
		j2jServiceDef.setId(UUID.randomUUID().toString());
		j2jServiceDef.setOperationId(j2jOperation.getOperationId());
		j2jServiceDef.setServiceId(sd.getServiceID());

		j2jOperation.setJson2JsonServiceDefinition(j2jServiceDef);

		sd.getOperations().add(j2jOperation);
		sd = this.saveServiceDefinition(sd);
		return j2jServiceDef;
	}

	public HashMap<String, ClassMetadata> createOrUpdate(Json2JsonServiceDefinition j2jServiceDef,
			MultipartFile sourceRequestFile, MultipartFile destinationRequestFile, MultipartFile sourceResponseFile,
			MultipartFile destinationResponseFile) {
		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();
		try {

			Optional<ServiceDefinition> service = serviceRrepository.findById(j2jServiceDef.getServiceId());
			ServiceDefinition sd = null;
			if (service.isPresent()) {
				sd = service.get();
			} else {
				sd = new ServiceDefinition();
				sd.setServiceID(j2jServiceDef.getServiceId());
				sd.setName(j2jServiceDef.getName());
			}

			if (sd.getOperations() == null) {
				sd.setOperations(new HashSet<Operation>());
			}

			Operation j2jOperation = null;
			String defName = j2jServiceDef.getName();
			Optional<Operation> opr = sd.getOperations().stream().filter(op -> op.getAppOperationName() != null && defName.equalsIgnoreCase(op.getAppOperationName())).findFirst();
			if (opr.isPresent()) {
				j2jOperation = opr.get();
			} else {
				j2jOperation = new Operation();
				j2jOperation.setOperationId(UUID.randomUUID().toString());
			}

			cacheClearTask.removeServiceDefinition(sd.getName(), j2jOperation.getName(), sd.getVersion(), ServiceType.JSON2JSON.getType());

			Json2JsonServiceDefinition existingJ2j = null;
			Optional<Json2JsonServiceDefinition> existingJ2jOpr = repository
					.findByServiceIdAndOperationId(sd.getServiceID(), j2jOperation.getOperationId());

			if (existingJ2jOpr.isPresent()) {
//				serviceDefinitionService.createHistory("JSONTOJSON", service.get(), existingJ2jOpr.get().getOperationId(), null, existingJ2jOpr.get(),null,null);
				existingJ2j = existingJ2jOpr.get();
//				j2jServiceDef.setId(existingJ2j.getId());
//				compareCopyFileData(existingJ2j, j2jServiceDef);
				compareCopyFieldData(existingJ2j, j2jServiceDef);
				j2jServiceDef = existingJ2j;
			} else {
				j2jServiceDef.setId(UUID.randomUUID().toString());
				j2jServiceDef.setOperationId(j2jOperation.getOperationId());
			}

			j2jOperation.setApiName(j2jServiceDef.getApiName());
			j2jOperation.setApiDescription(j2jServiceDef.getApiDescription());
			j2jOperation.setAppOperationName(j2jServiceDef.getName());
			j2jOperation.setName(j2jServiceDef.getName());
			j2jOperation.setManualMapping( Objects.nonNull(j2jServiceDef.getManualMapping()) ? j2jServiceDef.getManualMapping() : false);
			if (sourceRequestFile != null)
				j2jOperation.setInputFormatType(getInputFormatType(sourceRequestFile));
			j2jOperation.setJson2JsonServiceDefinition(j2jServiceDef);

			ClassMetadata cm;

			//cm = saveFilesGetData(sd, j2jServiceDef, existingJ2j, sourceRequestFile, destinationRequestFile, sourceResponseFile, destinationResponseFile);
			if (Objects.nonNull(j2jOperation.getManualMapping()) && j2jOperation.getManualMapping()) {
				cm = getFilesData(sd, j2jServiceDef, sourceRequestFile, destinationRequestFile, sourceResponseFile, destinationResponseFile);
			} else {
				cm = saveFilesGetData(sd, j2jServiceDef, existingJ2j, sourceRequestFile, destinationRequestFile, sourceResponseFile, destinationResponseFile);
			}
			cm.getAdditionalProperties().put("inputFormatType", j2jOperation.getInputFormatType());
			returnData.put("operationInfo", cm);

			sd.getOperations().add(j2jOperation);
			sd = this.saveServiceDefinition(sd);

//			if(sourceRequestFileLocation != null || sourceResponseFileLocation != null) 
//				createOperationSchemaMapping( sourceRequestFileLocation, sourceResponseFileLocation, j2jOperation.getOperationId(), sd.getServiceID() );			
		} catch (Exception e) {
			e.printStackTrace();
			logger.error(e.getMessage());
		}

		return returnData;
	}

	public String getInputFormatType(MultipartFile sourceRequestFile) {
		String sourceRequest ="";
		String inputFormatType ="";
		try {
			if (sourceRequestFile != null) {
				sourceRequest = (new String(sourceRequestFile.getBytes(), StandardCharsets.UTF_8));
				inputFormatType = commonUtil.isXMLInput(sourceRequest);
				logger.info("inputFormatType == "+inputFormatType);
			}
		} catch (IOException e) {
			e.printStackTrace();
		}

		return inputFormatType;
	}

	private void compareCopyFieldData(Json2JsonServiceDefinition existingJ2j,
			Json2JsonServiceDefinition j2jServiceDef) {
		try {
			// copy all non null values from UI req to existing definition
			nullAwareBeanUtilsBean.copyProperties(existingJ2j, j2jServiceDef);
		} catch (IllegalAccessException | InvocationTargetException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	private ClassMetadata getFilesData(ServiceDefinition sd, Json2JsonServiceDefinition j2jServiceDef,
			MultipartFile sourceRequestFile, MultipartFile destinationRequestFile, MultipartFile sourceResponseFile,
			MultipartFile destinationResponseFile) {
		ClassMetadata cm = new ClassMetadata();
		try {
			if (sourceRequestFile != null) {
				j2jServiceDef.setSourceRequestFileName(sourceRequestFile.getOriginalFilename());
				j2jServiceDef.setSourceRequestFileData(new String(sourceRequestFile.getBytes(), StandardCharsets.UTF_8));
			}
			if (destinationRequestFile != null) {
				j2jServiceDef.setDestinationRequestFileName(destinationRequestFile.getOriginalFilename());
				j2jServiceDef.setDestinationRequestFileData(new String(destinationRequestFile.getBytes(), StandardCharsets.UTF_8));
			}
			if (sourceResponseFile != null) {
				j2jServiceDef.setSourceResponseFileName(sourceResponseFile.getOriginalFilename());
				j2jServiceDef.setSourceResponseFileData(new String(sourceResponseFile.getBytes(), StandardCharsets.UTF_8));
			}
			if (destinationResponseFile != null) {
				j2jServiceDef.setDestinationResponseFileName(destinationResponseFile.getOriginalFilename());
				j2jServiceDef.setDestinationResponseFileData(new String(destinationResponseFile.getBytes(), StandardCharsets.UTF_8));
			}

			cm.getAdditionalProperties().put("sourceRequestFileName", j2jServiceDef.getSourceRequestFileName());
			cm.getAdditionalProperties().put("destinationRequestFileName", j2jServiceDef.getDestinationRequestFileName());
			cm.getAdditionalProperties().put("sourceRequestFileData", j2jServiceDef.getSourceRequestFileData());
			cm.getAdditionalProperties().put("destinationRequestFileData", j2jServiceDef.getDestinationRequestFileData());
			cm.getAdditionalProperties().put("sourceResponseFileName", j2jServiceDef.getSourceResponseFileName());
			cm.getAdditionalProperties().put("destinationResponseFileName", j2jServiceDef.getDestinationResponseFileName());
			cm.getAdditionalProperties().put("sourceResponseFileData", j2jServiceDef.getSourceResponseFileData());
			cm.getAdditionalProperties().put("destinationResponseFileData",	j2jServiceDef.getDestinationResponseFileData());
			cm.getAdditionalProperties().put("operationId", j2jServiceDef.getOperationId());
			cm.getAdditionalProperties().put("serviceId", sd.getServiceID());
			cm.getAdditionalProperties().put("serviceType", ServiceType.JSON2JSON.toString());
			cm.getAdditionalProperties().put("reqMapping", j2jServiceDef.getReqMapping());
			cm.getAdditionalProperties().put("resMapping", j2jServiceDef.getResMapping());
			cm.getAdditionalProperties().put("manualMapping", j2jServiceDef.getManualMapping());
		} catch (IOException e) {
			e.printStackTrace();
		}

		return cm;
	}

	private ClassMetadata saveFilesGetData(ServiceDefinition sd, Json2JsonServiceDefinition j2jServiceDef,
			Json2JsonServiceDefinition existingJ2j, MultipartFile sourceRequestFile,
			MultipartFile destinationRequestFile, MultipartFile sourceResponseFile,
			MultipartFile destinationResponseFile) {
		ClassMetadata cm = new ClassMetadata();
		try {
			String applicationJarPath = env.getProperty("applicationJarFileLocation");
			String sourceRequestFileLocation = null, destinationRequestFileLocation = null, sourceResponseFileLocation = null, destinationResponseFileLocation = null;
			if (sourceRequestFile != null) {
				sourceRequestFileLocation = persistFiles(applicationJarPath, sd.getName(), sd.getVersion(),	j2jServiceDef.getName(), sourceRequestFile);
			}
			if (destinationRequestFile != null) {
				destinationRequestFileLocation = persistFiles(applicationJarPath, sd.getName(), sd.getVersion(), j2jServiceDef.getName(), destinationRequestFile);
			}
			if (sourceResponseFile != null) {
				sourceResponseFileLocation = persistFiles(applicationJarPath, sd.getName(), sd.getVersion(), j2jServiceDef.getName(), sourceResponseFile);
			}
			if (destinationResponseFile != null) {
				destinationResponseFileLocation = persistFiles(applicationJarPath, sd.getName(), sd.getVersion(), j2jServiceDef.getName(), destinationResponseFile);
			}

			String sourceRequestFileName = null;
			String destinationRequestFileName = null;
			String sourceRequestFileData = null;
			String destinationRequestFileData = null;
			String sourceResponseFileName = null;
			String destinationResponseFileName = null;
			String sourceResponseFileData = null;
			String destinationResponseFileData = null;

			if ((existingJ2j != null && existingJ2j.getSourceRequestFileName() != null)) {
				j2jServiceDef.setSourceRequestFileName(existingJ2j.getSourceRequestFileName());
			}

			if ((existingJ2j != null && existingJ2j.getDestinationRequestFileName() != null)) {
				j2jServiceDef.setDestinationRequestFileName(existingJ2j.getDestinationRequestFileName());
			}

			if ((existingJ2j != null && existingJ2j.getSourceResponseFileName() != null)) {
				j2jServiceDef.setSourceResponseFileName(existingJ2j.getSourceResponseFileName());
			}

			if ((existingJ2j != null && existingJ2j.getDestinationResponseFileName() != null)) {
				j2jServiceDef.setDestinationResponseFileName(existingJ2j.getDestinationResponseFileName());
			}

			if (sourceRequestFileLocation != null) {
				sourceRequestFileName = FilenameUtils.getName(sourceRequestFileLocation);
				sourceRequestFileData = FileUtils.readFileToString(new File(sourceRequestFileLocation), StandardCharsets.UTF_8);
				j2jServiceDef.setSourceRequestFileName(sourceRequestFileName);
				j2jServiceDef.setSourceRequestFileData(sourceRequestFileData);
			}

			if (destinationRequestFileLocation != null) {
				destinationRequestFileName = FilenameUtils.getName(destinationRequestFileLocation);
				destinationRequestFileData = FileUtils.readFileToString(new File(destinationRequestFileLocation), StandardCharsets.UTF_8);
				j2jServiceDef.setDestinationRequestFileName(destinationRequestFileName);
				j2jServiceDef.setDestinationRequestFileData(destinationRequestFileData);
			}

			if (sourceResponseFileLocation != null) {
				sourceResponseFileName = FilenameUtils.getName(sourceResponseFileLocation);
				sourceResponseFileData = FileUtils.readFileToString(new File(sourceResponseFileLocation), StandardCharsets.UTF_8);
				j2jServiceDef.setSourceResponseFileName(sourceResponseFileName);
				j2jServiceDef.setSourceResponseFileData(sourceResponseFileData);
			}

			if (destinationResponseFileLocation != null) {
				destinationResponseFileName = FilenameUtils.getName(destinationResponseFileLocation);
				destinationResponseFileData = FileUtils.readFileToString(new File(destinationResponseFileLocation), StandardCharsets.UTF_8);
				j2jServiceDef.setDestinationResponseFileName(destinationResponseFileName);
				j2jServiceDef.setDestinationResponseFileData(destinationResponseFileData);
			}

			cm.getAdditionalProperties().put("sourceRequestFileName", sourceRequestFileName);
			cm.getAdditionalProperties().put("destinationRequestFileName", destinationRequestFileName);
			cm.getAdditionalProperties().put("sourceRequestFileData", sourceRequestFileData);
			cm.getAdditionalProperties().put("destinationRequestFileData", destinationRequestFileData);
			cm.getAdditionalProperties().put("sourceResponseFileName", sourceResponseFileName);
			cm.getAdditionalProperties().put("destinationResponseFileName", destinationResponseFileName);
			cm.getAdditionalProperties().put("sourceResponseFileData", sourceResponseFileData);
			cm.getAdditionalProperties().put("destinationResponseFileData", destinationResponseFileData);
			cm.getAdditionalProperties().put("operationId", j2jServiceDef.getOperationId());
			cm.getAdditionalProperties().put("serviceId", sd.getServiceID());
			cm.getAdditionalProperties().put("serviceType", ServiceType.JSON2JSON.toString());

		} catch (IOException e) {
			e.printStackTrace();
		}
		return cm;
	}

	private ServiceDefinition saveServiceDefinition(ServiceDefinition sd) {
		return serviceRrepository.save(sd);
	}

	private String persistFiles(String applicationJarPath, String serviceName, Double version, String operationName,
			MultipartFile file) throws IOException {
		String path = applicationJarPath + File.separator + serviceName + "_" + version + File.separator
				+ operationName;
		String jsonFile = path + File.separator + file.getOriginalFilename();
		File dir = new File(path);
		if (!dir.exists())
			dir.mkdirs();
		InputStream inputStream = file.getInputStream();
		FileOutputStream outStream = new FileOutputStream(new File(jsonFile));
		byte[] contents = new byte[inputStream.available()];
		int length;
		while ((length = inputStream.read(contents)) > 0) {
			outStream.write(contents, 0, length);
		}
		inputStream.close();
		outStream.close();
		return jsonFile;
	}
/*
	private ClassMetadata createOperationSchemaMapping(String requestJSONLocation, String responseJSONLocation,
			String operationId, String serviceID) {
		ClassMetadata cm = new ClassMetadata();
		try {
			String requestFileName = FilenameUtils.getBaseName(requestJSONLocation);
			// String responseFileName = FilenameUtils.getBaseName( responseJSONLocation );
			String requestData = FileUtils.readFileToString(new File(requestJSONLocation), StandardCharsets.UTF_8);
			// String responseData = FileUtils.readFileToString( new File(
			// responseJSONLocation ), StandardCharsets.UTF_8 );

			cm.getAdditionalProperties().put("requestFileName", requestFileName);
			// cm.getAdditionalProperties().put("responseFileName", responseFileName);
			cm.getAdditionalProperties().put("requestData", requestData);
			// cm.getAdditionalProperties().put("responseData", responseData);

			OperationMapping mapping = operationMappingRepository.findByOperationIdAndServiceId(operationId, serviceID);
			if (mapping == null) {
				mapping = new OperationMapping();
				mapping.setOperationId(operationId);
				mapping.setServiceId(serviceID);
			}

			mapping.setRequestJsonData(requestData);
			mapping.setRequestJsonName(requestFileName);
			// mapping.setResponseJsonData( responseData );
			// mapping.setResponseJsonName( responseFileName );

			operationMappingRepository.saveAndFlush(mapping);
		} catch (Exception e) {
			logger.error(
					"Failed to store operation and schema files mapping for serviceId = {}, operation {}. Reason - {} ",
					serviceID, operationId, e);
		}
		return cm;
	}*/

	public HashMap<String, OrchestrationRequest> createOrUpdateOrchestration(
			OrchestrationRequest mainOrchestrationRequest) {
		HashMap<String, OrchestrationRequest> returnData = new HashMap<String, OrchestrationRequest>();

		Optional<ServiceDefinition> service = serviceRrepository.findById(mainOrchestrationRequest.getServiceId());
		ServiceDefinition sd = null;
		if (service.isPresent()) {
			sd = service.get();
		} else {
			sd = new ServiceDefinition();
			sd.setServiceID(UUID.randomUUID().toString());
		}

		if (sd.getOperations() == null) {
			sd.setOperations(new HashSet<Operation>());
		}

		Operation orchestrationOperation = null;
		Optional<Operation> opr = sd.getOperations().stream().filter(op -> op.getAppOperationName() != null
				&& mainOrchestrationRequest.getName().equalsIgnoreCase(op.getAppOperationName())).findFirst();
		if (opr.isPresent()) {
			orchestrationOperation = opr.get();
		} else {
			orchestrationOperation = new Operation();
			orchestrationOperation.setOperationId(UUID.randomUUID().toString());
		}

		cacheClearTask.removeServiceDefinition(sd.getName(), orchestrationOperation.getName(), sd.getVersion(),
				ServiceType.JSON2JSON.getType());

		mainOrchestrationRequest.setOperationId(orchestrationOperation.getOperationId());
		orchestrationOperation.setApiName(mainOrchestrationRequest.getApiName());
		orchestrationOperation.setApiDescription(mainOrchestrationRequest.getApiDescription());
		orchestrationOperation.setAppOperationName(mainOrchestrationRequest.getName());
		orchestrationOperation.setName(mainOrchestrationRequest.getName());
		if (orchestrationOperation.getOrchestrationEntity() == null) {
			orchestrationOperation.setOrchestrationEntity(new HashSet<OrchestrationEntity>());
		}

		returnData.put("operationInfo", mainOrchestrationRequest);

		sd.getOperations().add(orchestrationOperation);
		sd = this.saveServiceDefinition(sd);

		return returnData;
	}

	public HashMap<String, OrchestrationEntity> createOrUpdateOrchestrationNew(
			OrchestrationEntity orchestrationEntityReq) throws IOException {
		HashMap<String, OrchestrationEntity> returnData = new HashMap<String, OrchestrationEntity>();
		// String applicationJarPath = env.getProperty("applicationJarFileLocation");

		Optional<ServiceDefinition> service = serviceRrepository.findById(orchestrationEntityReq.getServiceId());
		ServiceDefinition sd = null;
		if (service.isPresent()) {
			sd = service.get();
		} else {
			sd = new ServiceDefinition();
			sd.setServiceID(UUID.randomUUID().toString());
		}

		if (sd.getOperations() == null) {
			sd.setOperations(new HashSet<Operation>());
		}

		Operation orchestrationOperation = null;
		Optional<Operation> opr = sd.getOperations().stream().filter(op -> op.getOperationId() != null
				&& orchestrationEntityReq.getOperationId().equalsIgnoreCase(op.getOperationId())).findFirst();
		if (opr.isPresent()) {
			orchestrationOperation = opr.get();
		} else {
			orchestrationOperation = new Operation();
			orchestrationOperation.setOperationId(UUID.randomUUID().toString());
		}

		cacheClearTask.removeServiceDefinition(sd.getName(), orchestrationOperation.getName(), sd.getVersion(),
				ServiceType.ORCHESTRATION.getType());

		orchestrationRepository.deleteByOrchOperationIdAndOperationIdAndApiSequence(
				orchestrationEntityReq.getOrchOperationId(), orchestrationEntityReq.getOperationId(),
				orchestrationEntityReq.getApiSequence());

		if (orchestrationOperation.getOrchestrationEntity() == null) {
			orchestrationOperation.setOrchestrationEntity(new HashSet<OrchestrationEntity>());
		}

		/*
		 * if (processLogicFile != null) {
		 * orchestrationEntityReq.setProcessLogicFilename(processLogicFile.
		 * getOriginalFilename());
		 * serviceDefinitionService.persistFilesJsonToXML(applicationJarPath,
		 * sd.getName(), sd.getVersion(), orchestrationOperation.getName(),
		 * processLogicFile); }
		 */

		orchestrationOperation.getOrchestrationEntity().add(orchestrationEntityReq);

		returnData.put("operationInfo", orchestrationEntityReq);

		sd.getOperations().add(orchestrationOperation);
		sd = this.saveServiceDefinition(sd);

		return returnData;
	}

	public void enableDRServers(EnableDRRequest request) {

		if ("JSON2JSON".equals(request.getParam())) {
			repository.enableDR(request.getId(), request.getStatus());
		}
		if ("JSON2XML".equals(request.getParam())) {
			xmlRepository.enableDR(request.getId(), request.getStatus());
		}

		try {
			String serviceName = "";
			String operationName = "";
			Double version = 1.1;
			List<Object[]> results = null;
			repository.retrieveJsonServiceDetails(request.getId());

			if ("JSON2XML".equals(request.getParam())) {
				results = repository.retrieveXMLServiceDetails(request.getId());
			} else if ("JSON2JSON".equals(request.getParam())) {
				results = repository.retrieveJsonServiceDetails(request.getId());
			}

			if (results != null && results.size() > 0) {
				Object[] result = results.get(0);

				serviceName = (result[0] != null ? (String) result[0] : null);
				operationName = (result[1] != null ? (String) result[1] : null);
				version = (result[2] != null ? (Double) result[2] : null);

				if ("JSON2XML".equals(request.getParam())) {
					cacheClearTask.removeServiceDefinition(serviceName, operationName, version,
							ServiceType.JSON2XML.getType());
				} else if ("JSON2JSON".equals(request.getParam())) {
					cacheClearTask.removeServiceDefinition(serviceName, operationName, version,
							ServiceType.JSON2JSON.getType());
				}
			}

		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
	}

	public Map<String, EmailAdapterEntity> createEmailAdapter(EmailAdapterEntity emailAdapterEntity,
			MultipartFile emailSmsBodyFileName) throws IOException {
		HashMap<String, EmailAdapterEntity> returnData = new HashMap<>();
		String applicationJarPath = env.getProperty("applicationJarFileLocation");

		Optional<ServiceDefinition> service = serviceRrepository.findById(emailAdapterEntity.getServiceId());

		ServiceDefinition sd = null;
		if (service.isPresent()) {
			sd = service.get();
		} else {
			sd = new ServiceDefinition();
			sd.setServiceID(UUID.randomUUID().toString());
		}

		if (sd.getOperations() == null) {
			sd.setOperations(new HashSet<Operation>());
		}

		Operation emailAdpterOperation = null;
		EmailAdapterEntity obj =null;
		Optional<Operation> opr = sd.getOperations().stream().filter(op -> op.getAppOperationName() != null
				&& emailAdapterEntity.getName().equalsIgnoreCase(op.getAppOperationName())).findFirst();
		if (opr.isPresent()) {
			emailAdpterOperation = opr.get();
			obj = emailAdapterRepository.findByServiceIdAndOperationId(emailAdapterEntity.getServiceId(),
						opr.get().getOperationId());
		} else {
			emailAdpterOperation = new Operation();
			emailAdpterOperation.setOperationId(UUID.randomUUID().toString());
		}

		
		 obj = emailAdapterRepository.findByServiceIdAndOperationId(emailAdapterEntity.getServiceId(),
				opr.get().getOperationId());
		
//		serviceDefinitionService.createHistory("EMAIL", service.get(), obj.getOperationId(), null, null,obj,null);

		if (obj != null && obj.getId() > 0) {
			cacheClearTask.removeServiceDefinition(sd.getName(), emailAdpterOperation.getName(), sd.getVersion(),
					ServiceType.JSON2JSON.getType());
			emailAdapterEntity.setId(obj.getId());
		}
		if (emailSmsBodyFileName != null && !emailSmsBodyFileName.isEmpty()) {
			serviceDefinitionService.persistFilesJsonToXML(applicationJarPath, sd.getName(), sd.getVersion(),
					emailAdpterOperation.getName(), emailSmsBodyFileName);
			emailAdapterEntity.setEmailSmsBodyFilename(emailSmsBodyFileName.getOriginalFilename());
		}

		emailAdapterEntity.setOperationId(emailAdpterOperation.getOperationId());
		emailAdpterOperation.setApiName(emailAdapterEntity.getApiName());
		emailAdpterOperation.setApiDescription(emailAdapterEntity.getApiDescription());
		emailAdpterOperation.setAppOperationName(emailAdapterEntity.getName());
		emailAdpterOperation.setName(emailAdapterEntity.getName());

		emailAdapterRepository.save(emailAdapterEntity);

		returnData.put("operationInfo", emailAdapterEntity);

		sd.getOperations().add(emailAdpterOperation);
		sd = this.saveServiceDefinition(sd);
		return returnData;
	}

	public void deleteOrchestration(String operationId, String orchOperationId, int apiSequence) {
		
		OrchestrationEntity orchestrationEntity = null;
		orchestrationEntity = orchestrationRepository.findByOrchOperationIdAndOperationIdAndApiSequence(orchOperationId, operationId,
				apiSequence);
		
//		serviceDefinitionService.createHistory("ORCHESTRATION", null, orchOperationId, null, null, null,orchestrationEntity);
		
		orchestrationRepository.deleteByOrchOperationIdAndOperationIdAndApiSequence(orchOperationId, operationId,
				apiSequence);
		
		
	}

}