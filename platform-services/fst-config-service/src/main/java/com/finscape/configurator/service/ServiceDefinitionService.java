package com.finscape.configurator.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.modelmapper.ModelMapper;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.jsonschema2pojo.SourceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.google.common.collect.Sets;
import com.finscape.configurator.cache.CacheClearTask;
import com.finscape.configurator.config.Constants;
import com.finscape.configurator.config.ServicesConfig;
import com.finscape.configurator.config.YAMLConfig;
import com.finscape.configurator.config.freemarker.JsonUtil;
import com.finscape.configurator.config.freemarker.TemplateManager;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.metadata.builder.ConstructMetadata;
import com.finscape.configurator.utils.CommonUtil;
import com.finscape.commonlib.dto.ClassMetadataDTO;
import com.finscape.commonlib.dto.Json2JsonServiceDefinitionDTO;
import com.finscape.commonlib.dto.OperationDTO;
import com.finscape.commonlib.dto.OperationListDTO;
import com.finscape.commonlib.dto.OrchestrationEntityDTO;
import com.finscape.commonlib.dto.ServiceDefinitionListDTO;
import com.finscape.commonlib.model.APIGroup;
import com.finscape.commonlib.model.AvailableAPIs;
import com.finscape.commonlib.model.Catalogue;
import com.finscape.commonlib.model.Category;
import com.finscape.commonlib.model.ChannelOperation;
import com.finscape.commonlib.model.ClassMetadata;
import com.finscape.commonlib.model.ClassType;
import com.finscape.commonlib.model.DatabaseDetails;
import com.finscape.commonlib.model.DatabaseDetailsHistory;
import com.finscape.commonlib.model.EmailAdapterEntity;
import com.finscape.commonlib.model.EmailAdapterHistoryEntity;
import com.finscape.commonlib.model.FieldList;
import com.finscape.commonlib.model.IsoMapping;
import com.finscape.commonlib.model.Json2JsonServiceDefinition;
import com.finscape.commonlib.model.Json2JsonServiceDefinitionHistory;
import com.finscape.commonlib.model.JsonToXML;
import com.finscape.commonlib.model.JsonToXMLHistory;
import com.finscape.commonlib.model.Operation;
import com.finscape.commonlib.model.OperationHistory;
import com.finscape.commonlib.model.OperationMapping;
import com.finscape.commonlib.model.OrchestrationEntity;
import com.finscape.commonlib.model.OrchestrationHistoryEntity;
import com.finscape.commonlib.model.ServiceCategory;
import com.finscape.commonlib.model.ServiceChannel;
import com.finscape.commonlib.model.ServiceDefinition;
import com.finscape.commonlib.model.ServiceDefinitionHistory;
import com.finscape.commonlib.model.ServiceModule;
import com.finscape.commonlib.model.ServiceOperation;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.model.Source;
import com.finscape.commonlib.model.StatusType;
import com.finscape.commonlib.model.SwiftTransferDefinition;
import com.finscape.commonlib.model.SwiftType;
import com.finscape.commonlib.repository.APIGroupRepository;
import com.finscape.commonlib.repository.CategoryRepository;
import com.finscape.commonlib.repository.ClassMetadataRepository;
import com.finscape.commonlib.repository.DatabaseDetailHistoryRepository;
import com.finscape.commonlib.repository.DatabaseDetailRepository;
import com.finscape.commonlib.repository.EmailAdapterHistoryEntityRepository;
import com.finscape.commonlib.repository.EmailAdapterRepository;
import com.finscape.commonlib.repository.FieldRepository;
import com.finscape.commonlib.repository.IsoMappingRepository;
import com.finscape.commonlib.repository.Json2JsonServiceDefinitionHistoryRepository;
import com.finscape.commonlib.repository.Json2JsonServiceDefinitionRepository;
import com.finscape.commonlib.repository.JsonToXMLHistoryRepository;
import com.finscape.commonlib.repository.JsonToXMLRepository;
import com.finscape.commonlib.repository.OperationHistoryRepository;
import com.finscape.commonlib.repository.OperationMappingRepository;
import com.finscape.commonlib.repository.OperationRepository;
import com.finscape.commonlib.repository.OrchestrationHistoryRepository;
import com.finscape.commonlib.repository.OrchestrationRepository;
import com.finscape.commonlib.repository.ServiceDefinitionHisRepository;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;
import com.finscape.commonlib.repository.SwiftAdapterRepository;
import com.finscape.commonlib.request.CloningOperationRequest;
import com.finscape.commonlib.request.CloningServiceRequest;
import com.finscape.commonlib.request.ImportServiceRequest;
import com.finscape.commonlib.request.SwiftAdapterRequest;
import com.finscape.commonlib.utils.AESEncryption;

import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.template.Configuration;
import freemarker.template.TemplateHashModel;

@Service
public class ServiceDefinitionService {

	static Logger logger = LoggerFactory.getLogger(ServiceDefinitionService.class);

	@Autowired
	ServiceDefinitionRepository repository;
	
	@Autowired
	SwiftAdapterRepository swiftAdapterRepository;
	
	@Autowired
	IsoMappingRepository isoMappingRepository;

	@Autowired
	FieldRepository fieldRepository;

	@Autowired
	DatabaseDetailRepository dbDetailRepository;

	@Autowired
	JsonToXMLRepository jsonToXMLRepository;

	@Autowired
	EmailAdapterRepository emailRepository;

	@Autowired
	OrchestrationRepository orchestrationRepository;

	@Autowired
	Json2JsonServiceDefinitionRepository json2JsonServiceDefinitionRepository;

	@Autowired
	ClassMetadataRepository classMetadataRepository;

	@Autowired
	OperationRepository operationRepository;

	@Autowired
	CacheClearTask cacheClearTask;

	@Autowired
	ChannelOperationService channelOperationService;

	@Autowired
	ChannelService channelService;

	@Autowired
	OperationMappingRepository operationMappingRepository;

	@Autowired
	CategoryRepository categoryRepository;

	@Autowired
	APIGroupRepository apiGroupRepository;

	@Autowired
	Environment env;

	@Autowired
	YAMLConfig yamlConfig;

	@Autowired
	private ServicesConfig servicesConfig;

	@Autowired
	private TemplateManager templateManager;
	
	@Autowired
	OperationHistoryRepository operationHistoryRepository;
	
	@Autowired
	ServiceDefinitionHisRepository serviceDefinitionHisRepository;
	
	@Autowired
	JsonToXMLHistoryRepository jsonToXMLHistoryRepository;
	
	@Autowired
	Json2JsonServiceDefinitionHistoryRepository json2JsonServiceDefinitionHistoryRepository;
	
	@Autowired
	EmailAdapterHistoryEntityRepository emailAdapterHistoryEntityRepository;
	
	@Autowired
	OrchestrationHistoryRepository orchestrationHistoryRepository;
	
	@Autowired
	DatabaseDetailHistoryRepository databaseDetailHistoryRepository;
	
	@Autowired 
	CommonUtil commonUtil;

	JSONParser jsonParser = new JSONParser();

	@PostConstruct
	private void initialize() {
		try {
			String templatesPath = servicesConfig.getDir();
			templateManager.setTemplateDirectory(templatesPath);
			logger.info("Templates Path = {}", templatesPath);
		} catch (Exception e) {
			logger.error("Failed to initialize Swagger template. Reason - {}", e);
		}
	}

	public List<ServiceDefinition> getAllServiceDefinitions() {
		Set<StatusType> statuses = new HashSet<StatusType>();
		statuses.add(StatusType.ACTIVE);
		statuses.add(StatusType.INACTIVE);
		List<ServiceDefinition> serviceList = repository.findAllByStatusInOrderByCreatedDateDesc(statuses);
		for (ServiceDefinition serviceDefinition : serviceList) {
			Set<Operation> operations = serviceDefinition.getOperations().stream()
					.filter(operation -> operation.getApiName() != null).collect(Collectors.toSet());
			serviceDefinition.setOperations(operations);
		}
		if (serviceList.size() > 0) {
			return serviceList;
		} else {
			return new ArrayList<ServiceDefinition>();
		}
	}

	public Page<ServiceDefinitionListDTO> getAllServicesPagination(int pageNo, int pageSize) {
		Page<ServiceDefinitionListDTO> page = null;

		try {
			List<ServiceDefinitionListDTO> services = new ArrayList<>();
			page = new PageImpl<>(services);

			Pageable pageable = PageRequest.of((pageNo - 1), pageSize);
			List<Object[]> result2 = repository.getAllServicesDetails(pageable);

			Map<String, ServiceDefinitionListDTO> servicesMap = prepareServiceMap(result2);

			for (Map.Entry<String, ServiceDefinitionListDTO> entry : servicesMap.entrySet()) {
				ServiceDefinitionListDTO serviceDefinition = entry.getValue();
				Set<OperationListDTO> operations = mapOperationsMap(result2, serviceDefinition.getServiceID());
				serviceDefinition.setOperations(operations);
				services.add(serviceDefinition);
			}
			page = new PageImpl<>(services);
			
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("Unable to get services due to :: ", e);
		}
		return page;
	}
	
	public List<ServiceDefinitionListDTO> getAllServices() {
		List<ServiceDefinitionListDTO> services = new ArrayList<>();
		try {
			List<Object[]> result2 = repository.getAllServicesDetails();

			Map<String, ServiceDefinitionListDTO> servicesMap = prepareServiceMap(result2);

			for (Map.Entry<String, ServiceDefinitionListDTO> entry : servicesMap.entrySet()) {
				ServiceDefinitionListDTO serviceDefinition = entry.getValue();
				Set<OperationListDTO> operations = mapOperationsMap(result2, serviceDefinition.getServiceID());
				serviceDefinition.setOperations(operations);
				services.add(serviceDefinition);
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("Unable to get services due to :: ", e);
		}
		return services;
	}

	/*
	 * private List<ServiceDefinition> prepareServices(List<Object[]> results) {
	 * List<ServiceDefinition> services = new ArrayList<ServiceDefinition>(); try {
	 * 
	 * for(Object[] objs: results) { ServiceDefinition serviceDefinition = new
	 * ServiceDefinition();
	 * serviceDefinition.setServiceID(objs[0]!=null?objs[0].toString():"");
	 * serviceDefinition.setName(objs[1]!=null?objs[1].toString():"");
	 * serviceDefinition.setVersion(objs[2]!=null?Double.parseDouble(objs[2].
	 * toString()):0);
	 * serviceDefinition.setServiceType(ServiceType.fromValue(objs[3].toString()));
	 * serviceDefinition.setCategory(objs[4]!=null?objs[4].toString():"");
	 * serviceDefinition.setModule(objs[5]!=null?objs[5].toString():""); StatusType
	 * statusType = null; for(StatusType s:StatusType.values()) {
	 * if(s.getStatus()==Integer.parseInt(objs[6].toString())) { statusType = s;
	 * break; } } serviceDefinition.setStatus(statusType);
	 * services.add(serviceDefinition); } } catch (Exception e) {
	 * logger.error("Unable to get services due to :: ",e); }
	 * 
	 * return services; }
	 */
	private Map<String, ServiceDefinitionListDTO> prepareServiceMap(List<Object[]> results) {
		Map<String, ServiceDefinitionListDTO> servicesMap = new LinkedHashMap<>();
		try {

			for (Object[] objs : results) {
				ServiceDefinitionListDTO serviceDefinition = new ServiceDefinitionListDTO();
				serviceDefinition.setServiceID(objs[0] != null ? objs[0].toString() : "");
				serviceDefinition.setName(objs[1] != null ? objs[1].toString() : "");
				serviceDefinition.setVersion(objs[2] != null ? Double.parseDouble(objs[2].toString()) : 0);
				serviceDefinition.setServiceType(ServiceType.fromValue(objs[3].toString()));
				serviceDefinition.setCategory(objs[4] != null ? objs[4].toString() : "");
				serviceDefinition.setModule(objs[5] != null ? objs[5].toString() : "");
				serviceDefinition.setStatus((StatusType) objs[6]);
				servicesMap.put(serviceDefinition.getServiceID(), serviceDefinition);
			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}

		return servicesMap;
	}

	private Set<OperationListDTO> mapOperationsMap(List<Object[]> allOps, String serviceId) {
		List<OperationListDTO> allOperations = new ArrayList<>();
		Set<OperationListDTO> operations = new HashSet<>();

		try {
			if (allOps != null && allOps.size() > 0) {
				for (Object[] arr : allOps) {
					OperationListDTO operation = new OperationListDTO();
					operation.setOperationId(arr[7] == null ? "" : (String) arr[7]);
					operation.setApiName(arr[8] == null ? "" : (String) arr[8]);
					operation.setAppOperationName(arr[9] == null ? "" : (String) arr[9]);
					operation.setApiDescription(arr[10] == null ? "" : (String) arr[10]);
					operation.setName(arr[11] == null ? "" : (String) arr[11]);
					operation.setSoapAction(arr[12] == null ? "" : (String) arr[12]);
					operation.setServicedefinition_serviceid(arr[13] == null ? "" : (String) arr[13]);
					operation.setRequestClass(arr[14] == null ? "" : (String) arr[14]);
					operation.setResponseClass(arr[15] == null ? "" : (String) arr[15]);
					operation.setServerURL(arr[16] == null ? "" : (String) arr[16]);
					if (serviceId.equals(arr[0].toString())) {
						allOperations.add(operation);
					}
				}
			}
			operations = Sets.newHashSet(allOperations);

		} catch (Exception e) {
			logger.error("Unable to get all operation at map operation method due to ::", e);
		}

		return operations;
	}

	public ServiceDefinition getServiceDefinition(String serviceID) throws RecordNotFoundException {
		Optional<ServiceDefinition> service = repository.findById(serviceID);

		if (service.isPresent()) {
			ServiceDefinition serviceDefinition = service.get();
			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2DB.getType())) {
				DatabaseDetails databaseDetails = dbDetailRepository.findByServiceId(serviceDefinition.getServiceID());
				serviceDefinition.setDbType(databaseDetails.getDatabaseType());
				serviceDefinition.setDbUserName(databaseDetails.getDatabaseUserName());
				
				String decodeText ="";
				try {
				    String encryptedPassword = databaseDetails.getDbPassword();
				    if (encryptedPassword != null && !encryptedPassword.isEmpty()) {
				        decodeText = AESEncryption.decodeText(encryptedPassword);
				    } else {
				    	logger.error("Error: Encrypted password is null or empty.");
				    }
				} catch (Exception e) {
				    e.printStackTrace();
				}
				serviceDefinition.setDbPassword(decodeText);
				serviceDefinition.setDbURL(databaseDetails.getDatabaseUrl());
				serviceDefinition.setDbDriverName(databaseDetails.getDatabaseDriverName());
			}

			return serviceDefinition;
		} else {
			throw new RecordNotFoundException("No record found : " + serviceID);
		}
	}
	
	public ServiceDefinition createOrUpdate(ServiceDefinition jsonRequestEntity) throws Exception {
		Optional<ServiceDefinition> service = repository.findById(jsonRequestEntity.getServiceID());
	
		String applicationJarPath = env.getProperty("applicationJarFileLocation");
		ServiceDefinition entity = null;
		if (service.isPresent()) {
			createServiceHistory(service.get());
			ServiceDefinition newEntity = service.get();
			newEntity.setApplicationServiceName(jsonRequestEntity.getApplicationServiceName());
			newEntity.setEndpointURL(jsonRequestEntity.getEndpointURL());
			newEntity.setRequestHeaderClass(jsonRequestEntity.getRequestHeaderClass());
			newEntity.setDescription(jsonRequestEntity.getDescription());
			newEntity.setDrStatus(jsonRequestEntity.getDrStatus());

			if (newEntity.getServiceType().equals(ServiceType.JSON2DB)) {
				DatabaseDetails dbDetails =dbDetailRepository.findByServiceId(newEntity.getServiceID());
				createDbHistory(dbDetails);
				dbDetails.setServiceId(newEntity.getServiceID());
				dbDetails.setDatabaseDriverName(jsonRequestEntity.getDbDriverName());
				
				String dbPasswordEdit = jsonRequestEntity.getDbPassword();
				String encodeTextSave = AESEncryption.encodeText(dbPasswordEdit);
				dbDetails.setDbPassword(encodeTextSave);
				dbDetails.setDatabaseType(jsonRequestEntity.getDbType());
				dbDetails.setDatabaseUrl(jsonRequestEntity.getDbURL());
				dbDetails.setDatabaseUserName(jsonRequestEntity.getDbUserName());
				dbDetailRepository.save(dbDetails);
			}
			
			try {
				newEntity = repository.save(newEntity);
				
				if (newEntity.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2JSON.getType())) {
					cacheClearTask.removeServiceDetails(newEntity.getName(), ServiceType.JSON2JSON.getType());
				}
				if (newEntity.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2XML.getType())) {
					cacheClearTask.removeServiceDetails(newEntity.getName(), ServiceType.JSON2XML.getType());
				}
				if (newEntity.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2DB.getType())) {
					cacheClearTask.removeServiceDetails(newEntity.getName(), ServiceType.JSON2DB.getType());
				}
				if (newEntity.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
					cacheClearTask.removeServiceDetails(newEntity.getName(), ServiceType.JSON2ISO.getType());
				}
			} catch (ConstraintViolationException constraintException) {
				constraintException.printStackTrace();
			}
		return newEntity;
		} else {
			try {
				try {
					entity = repository.save(jsonRequestEntity);
				} catch (DataIntegrityViolationException e) {
					for (Throwable t = e.getCause(); t != null; t = t.getCause()) {
						if (t.getMessage().contains("unique constraint")) {
							throw new Exception(t.getMessage());
						}
					}
				}
				ConstructMetadata cm = new ConstructMetadata();
				Source source = Source.JSON;
				/*if (entity.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
					// cm.generateServiceFolder(env.getProperty("commandFile"),
					// entity.getName()+"_"+entity.getVersion(), applicationJarPath);
					cm.generateApplicationJarsISO(env.getProperty("commandFileISO"), entity.getName(), entity.getVersion(), applicationJarPath);
					// entity.setClasses("ISO8583Format,ISO8583Response");
					entity.setClasses("ISO8583Response");
					entity.setPackageName("com.finscape.configurator.iso8583");
					
					if (entity.isParseISOMessage()) {
						Operation parseOperation = new Operation();
						parseOperation.setOperationId(UUID.randomUUID().toString());
						parseOperation.setName("UnPackISO8583Message");
						parseOperation.setAppOperationName("UnPackISO8583Message");
						if (entity.getOperations() == null) {
							entity.setOperations(new HashSet<Operation>());
						}
						entity.getOperations().add(parseOperation);
					}
					 
					if (entity.isConstructISOMessage()) {

						Operation constructOperation = new Operation();
						constructOperation.setOperationId(UUID.randomUUID().toString());
						constructOperation.setName("PackISO8583Message");
						constructOperation.setAppOperationName("PackISO8583Message");
						if (entity.getOperations() == null) {
							entity.setOperations(new HashSet<Operation>());
						}
						entity.getOperations().add(constructOperation);

					}

					IsoMapping isoMapping = new IsoMapping();
					isoMapping.setMappingID(UUID.randomUUID().toString());
					//isoMapping.setHostName(jsonRequestEntity.getIsoHostName());
					//isoMapping.setPort(jsonRequestEntity.getIsoPortNo());
					//isoMapping.setChannelName(jsonRequestEntity.getIsoChannelName());
					//isoMapping.setServiceId(entity.getServiceID());
					//entity.setIsoMetadata(isoMapping);
					source = Source.ISO;
				}*/
				if (entity.getServiceType().equals(ServiceType.JSON2DB)) {

					source = Source.SQL;
					DatabaseDetails dbDetails = new DatabaseDetails();
					dbDetails.setId(UUID.randomUUID().toString());
					dbDetails.setServiceId(entity.getServiceID());
					dbDetails.setDatabaseDriverName(jsonRequestEntity.getDbDriverName());
					
					String dbPasswordEdit = jsonRequestEntity.getDbPassword();
					if (dbPasswordEdit != null && !dbPasswordEdit.isEmpty()) {
					    String encodeTextSave = AESEncryption.encodeText(dbPasswordEdit);
					    dbDetails.setDbPassword(encodeTextSave);
					} else {
						logger.error("Error: Database password is null or empty.");
					}
					dbDetails.setDatabaseType(jsonRequestEntity.getDbType());
					dbDetails.setDatabaseUrl(jsonRequestEntity.getDbURL());
					dbDetails.setDatabaseUserName(jsonRequestEntity.getDbUserName());
					dbDetailRepository.save(dbDetails);
				}
				if (entity.getServiceType().equals(ServiceType.JSON2SOAP)) {
					cm.generateApplicationJars(env.getProperty("commandFile"), entity.getPackageName(),
							entity.getPackageName().replace(".", "/"), entity.getName(), entity.getSchemaLocation(),
							applicationJarPath, entity.getVersion());
					cm.generateBasicMetadata(applicationJarPath,
							applicationJarPath + "/" + entity.getName() + "_" + entity.getVersion() + "/"
									+ entity.getName() + "_" + entity.getVersion() + ".jar",
							entity.getWsdlLocation(), entity);
					source = Source.XSD;
				}
				if (entity.getRequestHeaderClass() == null || entity.getRequestHeaderClass().isEmpty()) {
					entity.setRequestHeaderClass(entity.getPackageName() + ".FCUBSHEADERType");
				}
				if (entity.getApplicationServiceName() == null || entity.getApplicationServiceName().isEmpty()) {
					entity.setApplicationServiceName(entity.getName());
				}
				String classNames = entity.getClasses();
				String serviceType = entity.getServiceType().getType();
				if (serviceType != null && serviceType.equalsIgnoreCase(ServiceType.JSON2SOAP.getType())
						|| serviceType.equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
					StringTokenizer st = null;
					if (classNames != null && classNames.length() > 0) {
						st = new StringTokenizer(classNames, ",");
						while (st.hasMoreTokens()) {
							ClassMetadata c = new ClassMetadata();
							String className = entity.getPackageName() + "." + st.nextToken();
							c.setFqnClassName(className);
							c.setSystem("destination");
							c.setSource(source);
							Class<?> cls = cm.loadClass(
									new File(applicationJarPath + "/" + entity.getName() + "_" + entity.getVersion()),
									className);
							Set<FieldList> fieldList = cm.processClassMetadata(applicationJarPath, entity.getName(),
									cls, null, c.getSource().getType(), "", false, entity.getVersion());
							c.setFieldList(fieldList);
							c.setMetadataID(UUID.randomUUID().toString());
							c.setServiceID(entity.getServiceID());
							classMetadataRepository.save(c);
						}
					}
				}

			} catch (Exception e) {
				e.printStackTrace();
				throw new Exception(e.getMessage());
			}
			try {
				entity = repository.save(entity);
				logger.info("Service Created..!");
			} catch (DataIntegrityViolationException e) {
				logger.error("error while creating service : " + e.getMessage());
				e.printStackTrace();
			}
			return entity;
		}
	}

	public void delete(String serviceID) throws RecordNotFoundException {
		Optional<ServiceDefinition> service = repository.findById(serviceID);

		if (service.isPresent()) {
			ServiceDefinition dbService = service.get();
			if (dbService.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2JSON.getType())) {
				cacheClearTask.removeServiceDetails(dbService.getName(), ServiceType.JSON2JSON.getType());
			}
			if (dbService.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2XML.getType())) {
				cacheClearTask.removeServiceDetails(dbService.getName(), ServiceType.JSON2XML.getType());
			}
			if (dbService.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2DB.getType())) {
				cacheClearTask.removeServiceDetails(dbService.getName(), ServiceType.JSON2DB.getType());
			}
			if (dbService.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
				cacheClearTask.removeServiceDetails(dbService.getName(), ServiceType.JSON2ISO.getType());
			}
			dbService.setStatus(StatusType.DELETED);
			repository.save(dbService);
		} else {
			throw new RecordNotFoundException("No record found : " + serviceID);
		}
	}

	public ServiceDefinition updateService(ServiceDefinition serviceDef) {
		Optional<ServiceDefinition> service = repository.findById(serviceDef.getServiceID());

		if (service.isPresent()) {
			ServiceDefinition newEntity = service.get();
			newEntity.setApplicationServiceName(serviceDef.getApplicationServiceName());
			newEntity.setEndpointURL(serviceDef.getEndpointURL());
			newEntity.setRequestHeaderClass(serviceDef.getRequestHeaderClass());
			newEntity = repository.save(newEntity);
			return newEntity;
		}
		return null;
	}

	public Set<Operation> getOperations(String serviceID) {
		Optional<ServiceDefinition> service = repository.findById(serviceID);

		if (service.isPresent()) {
			return service.get().getOperations();
		}
		return new HashSet<Operation>();
	}

//	public Set<ClassMetadata> getClassMetadata(String serviceID) {
//		Optional<ServiceDefinition> service = repository.findById(serviceID);
//
//		if (service.isPresent()) {
//			return service.get().getClassMetadata();
//		}
//		return new HashSet<ClassMetadata>();
//	}

	public Set<FieldList> getFieldList(String id, String classMetadataID) {
		Optional<ClassMetadata> classMetadata = classMetadataRepository.findById(classMetadataID);
		if (classMetadata.isPresent()) {
			ClassMetadata cm = classMetadata.get();
			return cm.getFieldList();
		}
		return null;
	}

	public HashMap<String, ClassMetadata> updateOperation(Operation operation, String serviceID,
			MultipartFile requestJSONFile, MultipartFile responseJSONFile) {
		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();
		String applicationJarPath = env.getProperty("applicationJarFileLocation");
		ServiceDefinition serviceDefinition = repository.findById(serviceID).get();
		operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
		String requestJSONLocation = null, responseJSONLocation = null;
		try {
			if (requestJSONFile != null) {
				requestJSONLocation = persistFiles(applicationJarPath, serviceDefinition.getName(),
						serviceDefinition.getVersion(), requestJSONFile);
			}
			if (responseJSONFile != null) {
				responseJSONLocation = persistFiles(applicationJarPath, serviceDefinition.getName(),
						serviceDefinition.getVersion(), responseJSONFile);
			}
		} catch (IOException e3) {
			e3.printStackTrace();
		}
		try {
			boolean flg = false;
			// System.out.println("Hi Naresh ");
			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
				if (serviceDefinition.getOperations() != null && serviceDefinition.getOperations().size() > 0) {
					Set<Operation> opr = serviceDefinition.getOperations();
					for (Operation ope : opr) {
						if (operation.getName().equalsIgnoreCase(ope.getName())) {
							flg = true;
							ope.setName(operation.getName());
							ope.setApiName(operation.getApiName());
							ope.setApiDescription(operation.getApiDescription());
							ope.setAppOperationName(operation.getName());
							operation.setOperationId(ope.getOperationId());
							operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
							;
							// serviceDefinition.getOperations().add(updateEntity);
							// operationRepository.save(ope);
						}
					}
				} else {
					flg = true;
					operation.setAppOperationName(operation.getName());
					operation.setOperationId(UUID.randomUUID().toString());
					operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
					;
					serviceDefinition.getOperations().add(operation);
					repository.save(serviceDefinition);
				}
				if (!flg) {
					operation.setAppOperationName(operation.getName());
					operation.setOperationId(UUID.randomUUID().toString());
					operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
					;
					serviceDefinition.getOperations().add(operation);
					repository.save(serviceDefinition);
				}
			}
			String detinationReqFileName = "";
			if (requestJSONLocation != null && responseJSONLocation != null) {
				String commandFile = env.getProperty("commandFileForJSON");
				ConstructMetadata cm = null;
				try {
					cm = new ConstructMetadata();
				} catch (Exception e2) {
					e2.printStackTrace();
				}
				cm.generateApplicationJson(commandFile,
						serviceDefinition.getName() + "_" + serviceDefinition.getVersion(), applicationJarPath,
						requestJSONLocation, "com.tek.esb.dto.req", "com.tek.esb.dto.req".replace('.', '/'),
						responseJSONLocation, "com.tek.esb.dto.res", "com.tek.esb.dto.res".replace('.', '/'));
				try {
					cm.generateBasicMetadataForJSON(applicationJarPath,
							applicationJarPath + "/" + serviceDefinition.getName() + "_"
									+ serviceDefinition.getVersion() + "/output/" + serviceDefinition.getName() + "_"
									+ serviceDefinition.getVersion() + ".jar",
							serviceDefinition);
				} catch (Exception e2) {
					e2.printStackTrace();
				}
				try {
					String serviceType = serviceDefinition.getServiceType().getType();
					String reqJSONClasses = serviceDefinition.getRequestJSONclasses();
					StringTokenizer st1 = null;
					if (reqJSONClasses != null && reqJSONClasses.length() > 0) {
						st1 = new StringTokenizer(reqJSONClasses, ",");
						while (st1.hasMoreTokens()) {
							ClassMetadata c = new ClassMetadata();
							c.setServiceID(serviceDefinition.getServiceID());
							c.setSource(Source.JSON);
							String className = st1.nextToken();
							c.setFqnClassName(className);
							detinationReqFileName = className;
							if (operation.getClassMetadata() == null) {
								operation.setClassMetadata(new HashSet<ClassMetadata>());
							}
							c.setSystem("source");
							if (className.indexOf(".res.") >= 0) {
								c.setType(ClassType.Response);
							} else if (className.indexOf(".req.") >= 0) {
								c.setType(ClassType.Request);
							}
							Class<?> cls = cm.loadClass(new File(applicationJarPath + "/" + serviceDefinition.getName()
									+ "_" + serviceDefinition.getVersion() + "/output/"), className);
							Set<FieldList> fieldList = cm.processClassMetadata(applicationJarPath,
									serviceDefinition.getName(), cls, null, c.getSource().getType(), "", true,
									serviceDefinition.getVersion());
							c.setFieldList(fieldList);
							c.setMetadataID(UUID.randomUUID().toString());
//							if (serviceDefinition.getClassMetadata() == null) {
//								serviceDefinition.setClassMetadata(new HashSet<ClassMetadata>());
//							}
//							serviceDefinition.getClassMetadata().add(c);

							if (!serviceType.equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
								operation.getClassMetadata().add(c);
							} else {
								for (Operation op : serviceDefinition.getOperations()) {
									if (op.getOperationId().equalsIgnoreCase(operation.getOperationId())) {
										if (op.getClassMetadata() == null) {
											op.setClassMetadata(new HashSet<ClassMetadata>());
										}
										op.getClassMetadata().add(c);
									}
								}
							}
							// classMetadataRepository.save(c);
							repository.save(serviceDefinition);
						}
					}
					String resJSONClasses = serviceDefinition.getResponseJSONclasses();
					StringTokenizer st2 = null;
					if (resJSONClasses != null && resJSONClasses.length() > 0) {
						st2 = new StringTokenizer(resJSONClasses, ",");
						while (st2.hasMoreTokens()) {
							ClassMetadata c = new ClassMetadata();
							c.setServiceID(serviceDefinition.getServiceID());
							c.setSource(Source.JSON);
							String className = st2.nextToken();
							c.setFqnClassName(className);
							c.setSystem("source");
							if (operation.getClassMetadata() == null) {
								operation.setClassMetadata(new HashSet<ClassMetadata>());
							}
							if (className.indexOf(".res.") >= 0) {
								c.setType(ClassType.Response);
							} else if (className.indexOf(".req.") >= 0) {
								c.setType(ClassType.Request);
							}
							Class<?> cls = cm.loadClass(new File(applicationJarPath + "/" + serviceDefinition.getName()
									+ "_" + serviceDefinition.getVersion() + "/output/"), className);
							Set<FieldList> fieldList = cm.processClassMetadata(applicationJarPath,
									serviceDefinition.getName(), cls, null, c.getSource().getType(), "", true,
									serviceDefinition.getVersion());
							c.setFieldList(fieldList);
							c.setMetadataID(UUID.randomUUID().toString());
//							if (serviceDefinition.getClassMetadata() == null) {
//								serviceDefinition.setClassMetadata(new HashSet<ClassMetadata>());
//							}
//							serviceDefinition.getClassMetadata().add(c);
							if (!serviceType.equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
								operation.getClassMetadata().add(c);
							} else {
								for (Operation op : serviceDefinition.getOperations()) {
									if (op.getOperationId().equalsIgnoreCase(operation.getOperationId())) {
										if (op.getClassMetadata() == null) {
											op.setClassMetadata(new HashSet<ClassMetadata>());
										}
										op.getClassMetadata().add(c);
									}
								}
							}
							// classMetadataRepository.save(c);
							repository.save(serviceDefinition);
						}
					}
				} catch (Exception e1) {
					e1.printStackTrace();
				}
				String serviceType = serviceDefinition.getServiceType().getType();
				if (!serviceType.equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
					serviceDefinition = repository.save(serviceDefinition);
				}
			} else {
				Operation dbOperationData = operationRepository.getOne(operation.getOperationId());
				dbOperationData.setAppOperationName(operation.getAppOperationName());
				dbOperationData.setName(operation.getName());
				dbOperationData.setApiName(operation.getApiName());
				dbOperationData.setApiDescription(operation.getApiDescription());
				operation = dbOperationData;
			}
			String serviceType = serviceDefinition.getServiceType().getType();
			Source source = Source.JSON;
			if (serviceType != null && serviceType.equalsIgnoreCase(ServiceType.JSON2SOAP.getType())) {
				source = Source.XSD;
			} else if (serviceType != null && serviceType.equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
				source = Source.ISO;
			}
			if (serviceType.equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {

				ConstructMetadata cm = new ConstructMetadata();
				ClassMetadata c = new ClassMetadata();
				String className = detinationReqFileName;// serviceDefinition.getPackageName() + "." + st.nextToken();
				c.setFqnClassName(className);
				c.setSystem("destination");
				c.setSource(source);
				c.setType(ClassType.Request);
				Class<?> cls = cm.loadClass(new File(
						applicationJarPath + "/" + serviceDefinition.getName() + "_" + serviceDefinition.getVersion()),
						className);
				Set<FieldList> newFieldList = cm.processClassMetadata(applicationJarPath, serviceDefinition.getName(),
						cls, null, c.getSource().getType(), "", false, serviceDefinition.getVersion());
				c.setFieldList(newFieldList);
				c.setMetadataID(UUID.randomUUID().toString());
				c.setServiceID(serviceDefinition.getServiceID());
				classMetadataRepository.save(c);

				/*
				 * //String className = "com.finscape.configurator.iso8583.ISO8583Format"; if
				 * (operation.getName() != null &&
				 * "ParseISO8583Message".equalsIgnoreCase(operation.getName())) { className =
				 * "com.finscape.configurator.iso8583.ISO8583Response"; } List<Field> classFieldList =
				 * Arrays.asList(Class.forName(className).getDeclaredFields()); ClassMetadata
				 * classMetadata = new ClassMetadata();
				 * classMetadata.setMetadataID(UUID.randomUUID().toString());
				 * classMetadata.setFqnClassName(className);
				 * classMetadata.setSource(Source.ISO); classMetadata.setSystem("destination");
				 * classMetadata.setType(ClassType.Request); Set<FieldList> fieldList = new
				 * LinkedHashSet<FieldList>(); for (Field f : classFieldList) { FieldList field1
				 * = new FieldList(); field1.setID(UUID.randomUUID().toString());
				 * field1.setName(f.getName()); field1.setType(f.getType().getName());
				 * fieldList.add(field1); } classMetadata.setFieldList(fieldList);
				 */

				if (operation.getClassMetadata() == null) {
					operation.setClassMetadata(new LinkedHashSet<ClassMetadata>());
				}
				for (Operation op : serviceDefinition.getOperations()) {
					if (op.getOperationId().equalsIgnoreCase(operation.getOperationId())) {
						if (op.getClassMetadata() == null) {
							op.setClassMetadata(new LinkedHashSet<ClassMetadata>());
						}
						op.getClassMetadata().add(c);
					}
				}

//				if (serviceDefinition.getClassMetadata() == null) {
//					serviceDefinition.setClassMetadata(new HashSet<ClassMetadata>());
//				}
//				serviceDefinition.getClassMetadata().add(classMetadata);
//				classMetadata.setServiceID(serviceDefinition.getServiceID());
				returnData.put("Request", c);

				String resClassName = "com.finscape.configurator.iso8583.ISO8583Response";
				if (operation.getName() != null && "ParseISO8583Message".equalsIgnoreCase(operation.getName())) {
					resClassName = "com.finscape.configurator.iso8583.ISO8583Format";
				}
				List<Field> resClassFieldList = Arrays.asList(Class.forName(resClassName).getDeclaredFields());
				ClassMetadata resClassMetadata = new ClassMetadata();
				resClassMetadata.setMetadataID(UUID.randomUUID().toString());
				resClassMetadata.setFqnClassName(resClassName);
				resClassMetadata.setSource(Source.ISO);
				resClassMetadata.setSystem("destination");
				resClassMetadata.setType(ClassType.Response);
				Set<FieldList> responseFieldList = new HashSet<FieldList>();
				for (Field f : resClassFieldList) {
					FieldList field1 = new FieldList();
					field1.setID(UUID.randomUUID().toString());
					field1.setName(f.getName());
					field1.setType(f.getType().getName());
					responseFieldList.add(field1);
				}
				resClassMetadata.setFieldList(responseFieldList);
//				serviceDefinition.getClassMetadata().add(resClassMetadata);
//				resClassMetadata.setServiceID(serviceDefinition.getServiceID());
				returnData.put("Response", resClassMetadata);
				for (Operation op : serviceDefinition.getOperations()) {
					if (op.getOperationId().equalsIgnoreCase(operation.getOperationId())) {
						if (op.getClassMetadata() == null) {
							op.setClassMetadata(new HashSet<ClassMetadata>());
						}
						op.getClassMetadata().add(resClassMetadata);
					}
				}
			} else if (operation.getRequestClass() != null && operation.getResponseClass() != null
					&& !serviceType.equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
				Set<ClassMetadata> classList = classMetadataRepository
						.findByServiceID(serviceDefinition.getServiceID());
				for (ClassMetadata cm1 : classList) {
					if (cm1.getFqnClassName() != null && cm1.getSource().equals(source)
							&& (cm1.getFqnClassName().equalsIgnoreCase(operation.getRequestClass())
									|| cm1.getFqnClassName().equalsIgnoreCase(operation.getResponseClass()))) {
						if (operation.getClassMetadata() == null) {
							operation.setClassMetadata(new HashSet<ClassMetadata>());
						}
						operation.getClassMetadata().add(cm1);
						operationRepository.save(operation);
						if (cm1.getFqnClassName().equalsIgnoreCase(operation.getRequestClass())) {
							returnData.put("Request", cm1);
							cm1.setType(ClassType.Request);
						} else {
							returnData.put("Response", cm1);
							cm1.setType(ClassType.Response);
						}
						classMetadataRepository.save(cm1);
					}
				}
			} else {
				Optional<Operation> updateOperationEntity = operationRepository.findById(operation.getOperationId());
				if (updateOperationEntity.isPresent()) {
					Operation updateEntity = updateOperationEntity.get();
					updateEntity.setAppOperationName(operation.getAppOperationName());
					operationRepository.save(updateEntity);
				} else {
					operationRepository.save(operation);
				}
			}
			if (serviceType.equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
				serviceDefinition = repository.save(serviceDefinition);
			}
			createOperationSchemaMapping(requestJSONLocation, responseJSONLocation, operation.getOperationId(),
					serviceID);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return returnData;
	}

	public HashMap<String, ClassMetadata> createDBOperation(Operation operation, String serviceID,
			MultipartFile sourceRequestFile, MultipartFile destinationRequestFile, MultipartFile sourceResponseFile,
			MultipartFile destinationResponseFile) {

		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();
		ServiceDefinition serviceDefinition = repository.findById(serviceID).get();
		ServiceDefinition serviceDefinitionDummy = serviceDefinition;
		operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
		String sourceResponseFileLocation = null, destinationResponseFileLocation = null;
		String sourceRequestFileLocation = null, destinationRequestFileLocation = null;
		String applicationJarPath = env.getProperty("applicationJarFileLocation");

		try {

			String sourceRequestFileName = null;
			String destinationRequestFileName = null;
			String sourceResponseFileName = null;
			String destinationResponseFileName = null;

			String sourceRequestFileData = null;
			String destinationRequestFileData = null;
			String sourceResponseFileData = null;
			String destinationResponseFileData = null;

			if (sourceResponseFile != null) {
				sourceResponseFileLocation = persistFilesJsonToXML(applicationJarPath, serviceDefinition.getName(),
						serviceDefinition.getVersion(), operation.getName(), sourceResponseFile);
				if (sourceResponseFileLocation != null) {
					sourceResponseFileName = FilenameUtils.getName(sourceResponseFileLocation);
					sourceResponseFileData = FileUtils.readFileToString(new File(sourceResponseFileLocation),
							StandardCharsets.UTF_8);
				}
			}
			if (destinationResponseFile != null) {
				destinationResponseFileLocation = persistFilesJsonToXML(applicationJarPath, serviceDefinition.getName(),
						serviceDefinition.getVersion(), operation.getName(), destinationResponseFile);
				if (destinationResponseFileLocation != null) {
					destinationResponseFileName = FilenameUtils.getName(destinationResponseFileLocation);
					destinationResponseFileData = FileUtils.readFileToString(new File(destinationResponseFileLocation),
							StandardCharsets.UTF_8);
				}
			}
			if (destinationRequestFile != null) {
				destinationRequestFileLocation = persistFilesJsonToXML(applicationJarPath, serviceDefinition.getName(),
						serviceDefinition.getVersion(), operation.getName(), destinationRequestFile);
				if (destinationRequestFileLocation != null) {
					destinationRequestFileName = FilenameUtils.getName(destinationRequestFileLocation);
					destinationRequestFileData = FileUtils.readFileToString(new File(destinationRequestFileLocation),
							StandardCharsets.UTF_8);
				}
			}
			if (sourceRequestFile != null) {
				sourceRequestFileLocation = persistFilesJsonToXML(applicationJarPath, serviceDefinition.getName(),
						serviceDefinition.getVersion(), operation.getName(), sourceRequestFile);
				if (sourceRequestFileLocation != null) {
					sourceRequestFileName = FilenameUtils.getName(sourceRequestFileLocation);
					sourceRequestFileData = FileUtils.readFileToString(new File(sourceRequestFileLocation),
							StandardCharsets.UTF_8);
				}
			}

			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2XML.getType())) {
				cacheClearTask.removeServiceDefinition(serviceDefinition.getName(), operation.getName(),
						serviceDefinition.getVersion(), ServiceType.JSON2XML.getType());
			}
			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2DB.getType())) {
				cacheClearTask.removeServiceDefinition(serviceDefinition.getName(), operation.getName(),
						serviceDefinition.getVersion(), ServiceType.JSON2DB.getType());
			}

			if (serviceDefinition.getOperations() != null && serviceDefinition.getOperations().size() > 0) {
				Set<Operation> opr = serviceDefinition.getOperations();
				for (Operation ope : opr) {
					if (operation.getName().equalsIgnoreCase(ope.getName())) {
						Optional<Operation> updateOperationEntity = operationRepository.findById(ope.getOperationId());
						if (updateOperationEntity.isPresent()) {
							DatabaseDetails databaseDetailsEntity = dbDetailRepository.findByServiceId(operation.getServicedefinition_serviceid());
							createHistory("JSON2DB", serviceDefinitionDummy, ope.getOperationId(), null, null,null,null,databaseDetailsEntity);
							Operation updateEntity = updateOperationEntity.get();
							updateEntity.setAppOperationName(operation.getAppOperationName());
							updateEntity.setApiName(operation.getApiName());
							updateEntity.setApiDescription(operation.getApiDescription());
							updateEntity.setAppOperationName(operation.getAppOperationName());
							updateEntity.setQuery(operation.getQuery());
							updateEntity.setPrePostSetdata(operation.getPrePostSetdata());
							updateEntity.setManualMapping(operation.getManualMapping());
							operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
							operation.setOperationId(ope.getOperationId());
							if (sourceRequestFileName != null) {
								updateEntity.setSourceRequestFileName(sourceRequestFileName);
								updateEntity.setSourceRequestFileData(sourceResponseFileData);
							}
							if (destinationRequestFileName != null) {
								updateEntity.setDestinationRequestFileName(destinationRequestFileName);
								updateEntity.setDestinationRequestFileData(destinationRequestFileData);
							}
							if (sourceResponseFileName != null) {
								updateEntity.setSourceResponseFileName(sourceResponseFileName);
								updateEntity.setSourceResponseFileData(sourceResponseFileData);
							}
							if (destinationResponseFileName != null) {
								updateEntity.setDestinationResponseFileName(destinationResponseFileName);
								updateEntity.setDestinationResponseFileData(destinationResponseFileData);
							}
							serviceDefinition.getOperations().add(updateEntity);
						} else {
							operation.setAppOperationName(operation.getAppOperationName());
							operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
							;
							operation.setOperationId(UUID.randomUUID().toString());
							if (sourceRequestFileName != null) {
								operation.setSourceRequestFileName(sourceRequestFileName);
							}
							if (destinationRequestFileName != null) {
								operation.setDestinationRequestFileName(destinationRequestFileName);
							}
							if (sourceResponseFileName != null) {
								operation.setSourceResponseFileName(sourceResponseFileName);
							}
							if (destinationResponseFileName != null) {
								operation.setDestinationResponseFileName(destinationResponseFileName);
							}
							serviceDefinition.getOperations().add(operation);
						}
					}
				}
			} else {
				operation.setAppOperationName(operation.getAppOperationName());
				operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
				;
				operation.setOperationId(UUID.randomUUID().toString());
				if (sourceRequestFileName != null) {
					operation.setSourceRequestFileName(sourceRequestFileName);
					operation.setSourceRequestFileData(new String(sourceRequestFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (destinationRequestFileName != null) {
					operation.setDestinationRequestFileName(destinationRequestFileName);
					operation.setDestinationRequestFileData(new String(destinationRequestFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (sourceResponseFileName != null) {
					operation.setSourceResponseFileName(sourceResponseFileName);
					operation.setSourceResponseFileData(new String(sourceResponseFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (destinationResponseFileName != null) {
					operation.setDestinationResponseFileName(destinationResponseFileName);
					operation.setDestinationResponseFileData(new String(destinationResponseFile.getBytes(), StandardCharsets.UTF_8));
				}
				serviceDefinition.getOperations().add(operation);
			}
			if (operation.getOperationId() == null || "".equals(operation.getOperationId())) {
				operation.setOperationId(UUID.randomUUID().toString());
				operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());
				if (sourceRequestFileName != null) {
					operation.setSourceRequestFileName(sourceRequestFileName);
					operation.setSourceRequestFileData(new String(sourceRequestFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (destinationRequestFileName != null) {
					operation.setDestinationRequestFileName(destinationRequestFileName);
					operation.setDestinationRequestFileData(new String(destinationRequestFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (sourceResponseFileName != null) {
					operation.setSourceResponseFileName(sourceResponseFileName);
					operation.setSourceResponseFileData(new String(sourceResponseFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (destinationResponseFileName != null) {
					operation.setDestinationResponseFileName(destinationResponseFileName);
					operation.setDestinationResponseFileData(new String(destinationResponseFile.getBytes(), StandardCharsets.UTF_8));
				}
				serviceDefinition.getOperations().add(operation);
			}
			repository.save(serviceDefinition);

			ClassMetadata cm = new ClassMetadata();
			cm.getAdditionalProperties().put("operationId", operation.getOperationId());
			cm.getAdditionalProperties().put("serviceId", serviceDefinition.getServiceID());
			cm.getAdditionalProperties().put("serviceType", ServiceType.JSON2DB.toString());
			cm.getAdditionalProperties().put("backendSystem", serviceDefinition.getBackendSystem());
			cm.getAdditionalProperties().put("sourceRequestFileData", sourceRequestFileData);
			cm.getAdditionalProperties().put("destinationRequestFileData", destinationRequestFileData);
			cm.getAdditionalProperties().put("sourceResponseFileData", sourceResponseFileData);
			cm.getAdditionalProperties().put("destinationResponseFileData", destinationResponseFileData);

			returnData.put("operationInfo", cm);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return returnData;
	}

	public HashMap<String, ClassMetadata> createOperation(Operation operation, String serviceID,
			MultipartFile sourceRequestFile, MultipartFile destinationRequestFile, MultipartFile sourceResponseFile,
			MultipartFile destinationResponseFile) {
		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();
		String applicationJarPath = env.getProperty("applicationJarFileLocation");
		ServiceDefinition serviceDefinition = repository.findById(serviceID).get();

		String sourceRequestFileLocation = null, destinationRequestFileLocation = null, sourceResponseFileLocation = null, destinationResponseFileLocation = null;
		try {
			if (Objects.isNull(operation.getManualMapping()) || !operation.getManualMapping()) {
				if (sourceRequestFile != null) {
					sourceRequestFileLocation = persistFilesJsonToXML(applicationJarPath, serviceDefinition.getName(), serviceDefinition.getVersion(), operation.getName(), sourceRequestFile); 
				}
				if (destinationRequestFile != null) {
					destinationRequestFileLocation = persistFilesJsonToXML(applicationJarPath, serviceDefinition.getName(), serviceDefinition.getVersion(), operation.getName(), destinationRequestFile);
				}
				if (sourceResponseFile != null) {
					sourceResponseFileLocation = persistFilesJsonToXML(applicationJarPath, serviceDefinition.getName(), serviceDefinition.getVersion(), operation.getName(), sourceResponseFile); 
				}
				if (destinationResponseFile != null) {
					destinationResponseFileLocation = persistFilesJsonToXML(applicationJarPath, serviceDefinition.getName(), serviceDefinition.getVersion(), operation.getName(), destinationResponseFile);
				}
			}

		} catch (IOException e3) {
			e3.printStackTrace();
		}

		try {

			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2XML.getType())) {
				cacheClearTask.removeServiceDefinition(serviceDefinition.getName(), operation.getName(), serviceDefinition.getVersion(), ServiceType.JSON2XML.getType());
			}
			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2DB.getType())) {
				cacheClearTask.removeServiceDefinition(serviceDefinition.getName(), operation.getName(), serviceDefinition.getVersion(), ServiceType.JSON2DB.getType());
			}
			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
				cacheClearTask.removeServiceDefinition(serviceDefinition.getName(), operation.getName(), serviceDefinition.getVersion(), ServiceType.JSON2ISO.getType());
			}

			if (operation.getAppOperationName() == null || operation.getAppOperationName().length() == 0) {
				operation.setAppOperationName(operation.getName());
			}

			if (serviceDefinition.getOperations() != null && serviceDefinition.getOperations().size() > 0) {
				Set<Operation> opr = serviceDefinition.getOperations();
				for (Operation ope : opr) {
					if (operation.getName().equalsIgnoreCase(ope.getName())) {
						Optional<Operation> updateOperationEntity = operationRepository.findById(ope.getOperationId());

						if (updateOperationEntity.isPresent()) {
							Operation updateEntity = updateOperationEntity.get();
							updateEntity.setApiName(operation.getApiName());
							updateEntity.setApiDescription(operation.getApiDescription());
							updateEntity.setAppOperationName(operation.getName());
							updateEntity.setManualMapping(operation.getManualMapping());
							operation.setOperationId(ope.getOperationId());
							if (sourceRequestFile != null) {
								updateEntity.setSourceRequestFileName(sourceRequestFile.getOriginalFilename());
							}
							if (destinationRequestFile != null) {
								updateEntity.setDestinationRequestFileName(destinationRequestFile.getOriginalFilename());
							}
							if (sourceResponseFile != null) {
								updateEntity.setSourceResponseFileName(sourceResponseFile.getOriginalFilename());
							}
							if (destinationResponseFile != null) {
								updateEntity.setDestinationResponseFileName(destinationResponseFile.getOriginalFilename());
							}
							if (operation.getManualMapping() !=null && operation.getManualMapping()) {
								updateEntity.setManualMapping(operation.getManualMapping());
							}
							updateEntity.setInputFormatType(getInputFormatType(sourceRequestFile));
							operation.setInputFormatType(getInputFormatType(sourceRequestFile));
							serviceDefinition.getOperations().add(updateEntity);
						} else {
							operation.setInputFormatType(getInputFormatType(sourceRequestFile));
							operation.setAppOperationName(operation.getApiName());
							operation.setOperationId(UUID.randomUUID().toString());
							serviceDefinition.getOperations().add(operation);
						}
					}
				}
			} else {
				operation.setInputFormatType(getInputFormatType(sourceRequestFile));
				operation.setAppOperationName(operation.getApiName());
				operation.setOperationId(UUID.randomUUID().toString());
				serviceDefinition.getOperations().add(operation);
			}
			if (operation.getOperationId() == null || "".equals(operation.getOperationId())) {
				operation.setInputFormatType(getInputFormatType(sourceRequestFile));
				operation.setOperationId(UUID.randomUUID().toString());
				serviceDefinition.getOperations().add(operation);
			}

			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2XML.getType())) {
				JsonToXML jsonToXML = jsonToXMLRepository.findByServiceIDAndOperationID(serviceID, operation.getOperationId());

				if (jsonToXML == null) {
					jsonToXML = new JsonToXML();
					jsonToXML.setId(UUID.randomUUID().toString());
					jsonToXML.setOperationID(operation.getOperationId());
					jsonToXML.setServiceID(serviceDefinition.getServiceID());
				}else {
					try {
//						createHistory("JSON2XML", serviceDefinition, jsonToXML.getOperationID(), jsonToXML,null,null,null);
					} catch (Exception e) {
						logger.error("JSON2XML History Failed == "+e.getMessage());
					}
				}
				returnData = saveJson2XmlOperation(jsonToXML, operation, serviceDefinition, serviceID, sourceRequestFile, destinationRequestFile, sourceResponseFile, destinationResponseFile);
				//createOperationSchemaMappingXML(sourceRequestFileLocation, sourceResponseFileLocation, operation.getOperationId(), serviceID);
			}

			if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
				IsoMapping isoMapping = isoMappingRepository.findByServiceIdAndOperationId(serviceID, operation.getOperationId());
				if (isoMapping == null) {
					isoMapping = new IsoMapping();
					isoMapping.setMappingID(UUID.randomUUID().toString());
					isoMapping.setOperationId(operation.getOperationId());
					isoMapping.setServiceId(serviceDefinition.getServiceID());
				}else {
					//createHistory("JSON2ISO", serviceDefinition, isoMapping.getOperationID(), jsonToXML, null, null, null);
				}
				returnData = saveJson2isoOperation(isoMapping, operation, serviceDefinition, serviceID, sourceRequestFile, destinationRequestFile, sourceResponseFile, destinationResponseFile);
			}			
			repository.save(serviceDefinition);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return returnData;
	}

	private HashMap<String, ClassMetadata> saveJson2XmlOperation(JsonToXML jsonToXML, Operation operation,
			ServiceDefinition serviceDefinition, String serviceID, MultipartFile sourceRequestFile,
			MultipartFile destinationRequestFile, MultipartFile sourceResponseFile,
			MultipartFile destinationResponseFile) {
		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();
		try {

			jsonToXML.setHttpMethod(operation.getHttpMethod());
			jsonToXML.setHttpHeader(operation.getHttpHeader());
			jsonToXML.setPathParams(operation.getPathParams());
			jsonToXML.setContentType(operation.getContentType());
			jsonToXML.setContentTypeRespponse(operation.getContentTypeResponse());
			jsonToXML.setAuthenticationScheme(operation.getAuthScheme());
			jsonToXML.setServiceUrl(operation.getServerURL());
			jsonToXML.setUserId(operation.getXmlTokenUserName());
			jsonToXML.setPassword(operation.getXmlTokenPassword());
			jsonToXML.setToken(operation.getXmlToken());
			jsonToXML.setQueryParams(operation.getQueryParams());
			jsonToXML.setTokenHeaders(operation.getTokenHeaders());
			jsonToXML.setPrePostSetdata(operation.getPrePostSetdata().toString());
			jsonToXML.setDrServiceUrl(operation.getDrServiceUrl());
			jsonToXML.setDrTokenURL(operation.getDrTokenURL());
			jsonToXML.setFormUrlEncodedFields(operation.getFormUrlEncodedFields());
 
			ClassMetadata cm = new ClassMetadata();
			cm.getAdditionalProperties().put("operationId", operation.getOperationId());
			cm.getAdditionalProperties().put("serviceId", serviceDefinition.getServiceID());
			cm.getAdditionalProperties().put("serviceType", ServiceType.JSON2XML.toString());
			cm.getAdditionalProperties().put("backendSystem", serviceDefinition.getBackendSystem());

			//if (Objects.nonNull(operation.getManualMapping()) && operation.getManualMapping()) {
				if (sourceRequestFile != null) {
					jsonToXML.setSourceRequestFileName(sourceRequestFile.getOriginalFilename());
					jsonToXML.setSourceRequestFileData(new String(sourceRequestFile.getBytes(), StandardCharsets.UTF_8));
					cm.getAdditionalProperties().put("sourceRequestFileData", jsonToXML.getSourceRequestFileData());
				}
				if (destinationRequestFile != null) {
					jsonToXML.setDestinationRequestFileName(destinationRequestFile.getOriginalFilename());
					jsonToXML.setDestinationRequestFileData(new String(destinationRequestFile.getBytes(), StandardCharsets.UTF_8));
					cm.getAdditionalProperties().put("destinationRequestFileData", jsonToXML.getDestinationRequestFileData());
				}
				if (sourceResponseFile != null) {
					jsonToXML.setSourceResponseFileName(sourceResponseFile.getOriginalFilename());
					jsonToXML.setSourceResponseFileData(new String(sourceResponseFile.getBytes(), StandardCharsets.UTF_8));
					cm.getAdditionalProperties().put("sourceResponseFileData", jsonToXML.getSourceResponseFileData());
				}
				if (destinationResponseFile != null) {
					jsonToXML.setDestinationResponseFileName(destinationResponseFile.getOriginalFilename());
					jsonToXML.setDestinationResponseFileData(new String(destinationResponseFile.getBytes(), StandardCharsets.UTF_8));
					cm.getAdditionalProperties().put("destinationResponseFileData", jsonToXML.getDestinationResponseFileData());
				}
			/*} else {
				if (sourceRequestFile != null) {
					jsonToXML.setSourceRequestFileName(sourceRequestFile.getOriginalFilename());
					cm.getAdditionalProperties().put("sourceRequestFileData", new String(sourceRequestFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (destinationRequestFile != null) {
					jsonToXML.setDestinationRequestFileName(destinationRequestFile.getOriginalFilename());
					cm.getAdditionalProperties().put("destinationRequestFileData", new String(destinationRequestFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (sourceResponseFile != null) {
					jsonToXML.setSourceResponseFileName(sourceResponseFile.getOriginalFilename());
					cm.getAdditionalProperties().put("sourceResponseFileData", new String(sourceResponseFile.getBytes(), StandardCharsets.UTF_8));
				}
				if (destinationResponseFile != null) {
					jsonToXML.setDestinationResponseFileName(destinationResponseFile.getOriginalFilename());
					cm.getAdditionalProperties().put("destinationResponseFileData", new String(destinationResponseFile.getBytes(), StandardCharsets.UTF_8));
				}
			}*/

			cm.getAdditionalProperties().put("sourceRequestFileName", jsonToXML.getSourceRequestFileName());
			cm.getAdditionalProperties().put("destinationRequestFileName", jsonToXML.getDestinationRequestFileName());
			cm.getAdditionalProperties().put("sourceResponseFileName", jsonToXML.getSourceResponseFileName());
			cm.getAdditionalProperties().put("destinationResponseFileName", jsonToXML.getDestinationResponseFileName());
			cm.getAdditionalProperties().put("operationId", jsonToXML.getOperationID());
			cm.getAdditionalProperties().put("serviceId", jsonToXML.getServiceID());
			cm.getAdditionalProperties().put("serviceType", ServiceType.JSON2XML.toString());
			cm.getAdditionalProperties().put("reqMapping", jsonToXML.getReqMapping());
			cm.getAdditionalProperties().put("resMapping", jsonToXML.getResMapping());
			cm.getAdditionalProperties().put("manualMapping", operation.getManualMapping());
			cm.getAdditionalProperties().put("inputFormatType", operation.getInputFormatType());

			returnData.put("operationInfo", cm);
			jsonToXMLRepository.save(jsonToXML);

		} catch (Exception e) {
			e.printStackTrace();
		}
		return returnData;
	}

	private HashMap<String, ClassMetadata> saveJson2isoOperation(IsoMapping isoMapping, Operation operation,
			ServiceDefinition serviceDefinition, String serviceID, MultipartFile sourceRequestFile,
			MultipartFile destinationRequestFile, MultipartFile sourceResponseFile,
			MultipartFile destinationResponseFile) {
		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();
		try {

			isoMapping.setIsoChannelName(operation.getIsoChannelName() );
			isoMapping.setIsoHostName( operation.getIsoHostName() );
			isoMapping.setIsoPortNo( operation.getIsoPortNo() );
			isoMapping.setIsoOperationType( operation.getIsoOperationType() ); 
			
			ClassMetadata cm = new ClassMetadata();
			cm.getAdditionalProperties().put("operationId", operation.getOperationId());
			cm.getAdditionalProperties().put("serviceId", serviceDefinition.getServiceID());
			cm.getAdditionalProperties().put("serviceType", ServiceType.JSON2ISO.toString());
			cm.getAdditionalProperties().put("backendSystem", serviceDefinition.getBackendSystem());

			if (sourceRequestFile != null) {
				isoMapping.setSourceRequestFileData(new String(sourceRequestFile.getBytes(), StandardCharsets.UTF_8));
				cm.getAdditionalProperties().put("sourceRequestFileData", isoMapping.getSourceRequestFileData());
			}
			if (destinationRequestFile != null) {
				isoMapping.setDestinationRequestFileData(new String(destinationRequestFile.getBytes(), StandardCharsets.UTF_8));
				cm.getAdditionalProperties().put("destinationRequestFileData", isoMapping.getDestinationRequestFileData());
			}
			if (sourceResponseFile != null) {
				isoMapping.setSourceResponseFileData(new String(sourceResponseFile.getBytes(), StandardCharsets.UTF_8));
				cm.getAdditionalProperties().put("sourceResponseFileData", isoMapping.getSourceResponseFileData());
			}
			if (destinationResponseFile != null) {
				isoMapping.setDestinationResponseFileData(new String(destinationResponseFile.getBytes(), StandardCharsets.UTF_8));
				cm.getAdditionalProperties().put("destinationResponseFileData", isoMapping.getDestinationResponseFileData());
			}

			cm.getAdditionalProperties().put("sourceRequestFileName", operation.getSourceRequestFileName());
			cm.getAdditionalProperties().put("destinationRequestFileName", operation.getDestinationRequestFileName());
			cm.getAdditionalProperties().put("sourceResponseFileName", operation.getSourceResponseFileName());
			cm.getAdditionalProperties().put("destinationResponseFileName", operation.getDestinationResponseFileName());
			cm.getAdditionalProperties().put("operationId", isoMapping.getOperationId());
			cm.getAdditionalProperties().put("serviceId", isoMapping.getServiceId());
			cm.getAdditionalProperties().put("reqMapping", isoMapping.getReqMapping());
			cm.getAdditionalProperties().put("resMapping", isoMapping.getResMapping());
			cm.getAdditionalProperties().put("manualMapping", operation.getManualMapping());

			returnData.put("operationInfo", cm);
			isoMappingRepository.save(isoMapping);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return returnData;
	}
	String persistFilesJsonToXML(String applicationJarPath, String serviceName, Double version, String operationName,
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

	private String persistFiles(String applicationJarPath, String serviceName, Double version, MultipartFile file)
			throws IOException {
		String path = applicationJarPath + File.separator + serviceName + "_" + version;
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

	private String persistFiles(String applicationJarPath, String serviceName, Double version, String operationName,
			String fileContent, String fileName) throws IOException {
		String path = applicationJarPath + File.separator + serviceName + "_" + version + File.separator
				+ operationName;
		String jsonFile = path + File.separator + fileName;
		File dir = new File(path);
		if (!dir.exists())
			dir.mkdirs();
		FileOutputStream outStream = new FileOutputStream(new File(jsonFile));
		byte[] b = fileContent.getBytes();
		outStream.write(b, 0, b.length);
		outStream.getFD().sync();
		outStream.close();
		return jsonFile;
	}

	public void updateField(FieldList field, String serviceID) {
		FieldList dbFieldList = fieldRepository.getOne(field.getID());
		dbFieldList.setMapField(field.getMapField());
		dbFieldList.setDefaultValue(field.getDefaultValue());
		dbFieldList.setDescription(field.getDescription());
		dbFieldList.setRequired(field.getRequired());
		dbFieldList.setValidationRegEx(field.getValidationRegEx());
		dbFieldList.setMasked(field.isMasked());
		dbFieldList.setPrefix(field.getPrefix());
		dbFieldList.setSuffix(field.getSuffix());
		dbFieldList.setIsoCode(field.getIsoCode());
		dbFieldList.setIsoSubCode(field.getIsoSubCode());
		dbFieldList.setIsoSubCodeFlag(field.getIsoSubCodeFlag());
		fieldRepository.save(dbFieldList);
	}

	public void updateClassMetadata(ClassMetadata classMetadata, String serviceID) {
		ClassMetadata dbMetadata = classMetadataRepository.getOne(classMetadata.getMetadataID());
		dbMetadata.setJsonMapClass(classMetadata.getJsonMapClass());
		classMetadataRepository.save(dbMetadata);
	}

//	public void addClassMetadata(String serviceID, ClassMetadata classMetadata) {
//		ServiceDefinition service = repository.getOne(serviceID);
//		if (service.getClassMetadata() == null) {
//			service.setClassMetadata(new HashSet<ClassMetadata>());
//		}
//		service.getClassMetadata().add(classMetadata);
//		repository.save(service);
//	}

	public List<String> getMapClasses(String id, String operationID, String tabName) {
		Operation operation = operationRepository.getOne(operationID);
		List<String> mapClasses = new ArrayList<String>();
		for (ClassMetadata cm : operation.getClassMetadata()) {
			if (cm != null && cm.getType() != null && cm.getType().getType().equalsIgnoreCase(tabName)
					&& cm.getSource().getType().equalsIgnoreCase(SourceType.JSON.name())) {
				mapClasses.add(cm.getFqnClassName());
			}
		}
		return mapClasses;
	}

	public Map<String, Resource> exportService(String serviceID, String downloadFileName) throws Exception {
		ServiceDefinition service = repository.getOne(serviceID);
		for (Operation operation : service.getOperations()) {
			if(service.getServiceType().getType().equalsIgnoreCase("JSON2JSON")) {
				Optional<Json2JsonServiceDefinition> existingJ2jOpr = json2JsonServiceDefinitionRepository.findByServiceIdAndOperationId(service.getServiceID(), operation.getOperationId());
				if (existingJ2jOpr.isPresent()) {
					operation.setJson2JsonServiceDefinition(existingJ2jOpr.get());
				}
			}else if (service.getServiceType().getType().equalsIgnoreCase("JSON2XML")) {
				JsonToXML existingJ2jOpr = jsonToXMLRepository.findByServiceIDAndOperationID(service.getServiceID(), operation.getOperationId());
				if (existingJ2jOpr!= null) {
					operation.setJsonToXML(existingJ2jOpr);
				}
			}
			if (service.getServiceType().getType().equalsIgnoreCase("DBAdapter")) {
				DatabaseDetails existingDataBaseDtlsOpr = dbDetailRepository.findByServiceId(service.getServiceID());				
				service.setDatabaseDetails(existingDataBaseDtlsOpr);
			}
			if (service.getServiceType().getType().equalsIgnoreCase("ORCHESTRATION")) {
			    Optional<OrchestrationEntity> existingOrchDtlsOpr = orchestrationRepository.findByServiceIdAndOperationId(service.getServiceID(), operation.getOperationId());
			    Set<OrchestrationEntity> orchestrationEntity = new HashSet<>();
			    existingOrchDtlsOpr.ifPresent(orchestrationEntity::add);
			    operation.setOrchestrationEntity(orchestrationEntity);
			}
			if (service.getServiceType().getType().equalsIgnoreCase("EmailAdapter")) {
				EmailAdapterEntity existingEmailOpr = emailRepository.findByServiceIdAndOperationId(service.getServiceID(), operation.getOperationId());
				operation.setEmailAdapterEntity(existingEmailOpr);
			}
			if (service.getServiceType().getType().equalsIgnoreCase("ISOAdapter")) {
				IsoMapping existingIsoOpr = isoMappingRepository.findByServiceIdAndOperationId(service.getServiceID(), operation.getOperationId());
				operation.setIsoMetadata(existingIsoOpr);
			}
				 
			for (ClassMetadata cm : operation.getClassMetadata()) {
				for (FieldList f : cm.getFieldList()) {
					clearChildFields(f);
					// f.setID(null);
				}
				// cm.setMetadataID(null);
			}
			// operation.setOperationId(null);
		}

//		for (ClassMetadata cm : service.getClassMetadata()) {
//			for (FieldList f : cm.getFieldList()) {
//				clearChildFields(f);
//				f.setID(null);
//			}
//			cm.setMetadataID(null);
//		}
		// service.setServiceID(null);
		String applicationJarPath = env.getProperty("applicationJarFileLocation");
		String fileName = applicationJarPath + File.separator + service.getName() + "_" + service.getVersion() + ".json";
		try {
			ObjectMapper obj = new ObjectMapper();
			try (FileOutputStream fout = new FileOutputStream(new File(fileName))) {
				fout.write(obj.writeValueAsBytes(service));
				fout.flush();
			}

		} catch (Exception e) {
			fileName = applicationJarPath + File.separator + service.getName() + "_" + service.getVersion() + ".json";
			ObjectMapper obj = new ObjectMapper();
			try (FileOutputStream fout = new FileOutputStream(new File(fileName))) {
				fout.write(obj.writeValueAsBytes(service));
				fout.flush();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
			String currentTimeStamp = new SimpleDateFormat("ddMMyyyyHHmmss").format(new Date());
			String outputFileName = applicationJarPath + File.separator + service.getName() + "_" + service.getVersion() + "_"
					+ currentTimeStamp + ".zip";
			packContents(applicationJarPath, service.getName(), service.getVersion().toString(), outputFileName);
		}
		return createJarAndChecksum(applicationJarPath, service.getName(), service.getVersion());
	}

	private Map<String, Resource> createJarAndChecksum(String applicationJarPath, String name, Double version)
			throws Exception {
		String currentTimeStamp = new SimpleDateFormat("ddMMyyyyHHmmss").format(new Date());
		String outputFileName = applicationJarPath + File.separator + name + "_" + version + "_" + currentTimeStamp + ".zip";
		packContents(applicationJarPath, name, version.toString(), outputFileName);
		String checksum = generateChecksum(outputFileName);
		int lastDotPos = outputFileName.lastIndexOf(".");
		if (lastDotPos >= 0) {
			String checksumFile = outputFileName.substring(0, lastDotPos) + ".md5";
			try (FileOutputStream fout = new FileOutputStream(checksumFile)) {
				fout.write(checksum.getBytes());
			}
		}
		Resource resource = new ByteArrayResource(Files
				.readAllBytes(Paths.get(applicationJarPath, name + "_" + version + "_" + currentTimeStamp + ".zip")));
		HashMap<String, Resource> returnMap = new HashMap<>();
		returnMap.put(new File(outputFileName).getName(), resource);
		return returnMap;
	}

	private String generateChecksum(String fileName) throws IOException {
		try (InputStream is = Files.newInputStream(Paths.get(fileName))) {
			return org.apache.commons.codec.digest.DigestUtils.md5Hex(is);
		}
	}

	private void packContents(String appFolder, String serviceName, String version, String outFileName)
			throws IOException {
		String sourceFolderPath = appFolder + File.separator + serviceName + "_" + version;
		String destinationZipPath = outFileName;
		createServiceZip(sourceFolderPath,destinationZipPath, appFolder,serviceName,version);
		logger.info("Folder successfully compressed to ZIP.");
		}

	private void clearChildFields(FieldList f) {
		for (FieldList childField : f.getChildren()) {
			clearChildFields(childField);
			// childField.setID(null);
		}
	}

	public void importService(ImportServiceRequest request) throws Exception {
		MultipartFile zipFile = request.getImportServiceFile();
		String zipFileName = zipFile.getOriginalFilename();
		String applicationJarPath = env.getProperty("applicationJarFileLocation");
		StringTokenizer tokenizer = new StringTokenizer(zipFileName, "_");


		String firstToken = tokenizer.nextToken();
		String secondToken = tokenizer.nextToken();
		String name = firstToken + "_" + secondToken;
		String rootDirectory = applicationJarPath + File.separator + name + File.separator;

		try (ZipInputStream zipInputStream = new ZipInputStream(zipFile.getInputStream())) {
			ZipEntry zipEntry = zipInputStream.getNextEntry();
			while (zipEntry != null) {
				if (!zipEntry.isDirectory()) {
					String entryName = zipEntry.getName();
					if (entryName.toLowerCase().endsWith(".json") && !entryName.contains("/") && !entryName.contains(File.separator)) {
						// Read the file contents
						StringBuilder fin = new StringBuilder();
						try (BufferedReader br = new BufferedReader(new InputStreamReader(zipInputStream))) {
							String line;
							while ((line = br.readLine()) != null) {
								fin.append(line);
							}
						} catch (IOException e) {
							logger.error("Error reading file content: " + entryName, e);
						}

						ObjectMapper om = new ObjectMapper();
						try {
							ServiceDefinition serviceDefinition = om.readValue(fin.toString(), ServiceDefinition.class);
							ServiceType serviceType = serviceDefinition.getServiceType();
							Optional<ServiceDefinition> service = repository.findById(serviceDefinition.getServiceID());
							List<EmailAdapterEntity> emailAdapterList = new ArrayList<>();
							if (service.isPresent()) {
								if(serviceType.toString().equalsIgnoreCase("EMAIL")) {
									for (Operation operation : serviceDefinition.getOperations()) {
										emailAdapterList.add(operation.getEmailAdapterEntity());
									}
									repository.save(serviceDefinition);
									emailRepository.saveAll(emailAdapterList);
								}else {
									ServiceDefinition newEntity = service.get();
									String serviceName = newEntity.getName();
									name=serviceName;
									newEntity = repository.save(serviceDefinition);
								}
							} else {
								if(serviceType.toString().equalsIgnoreCase("EMAIL")) {
									for (Operation operation : serviceDefinition.getOperations()) {
										emailAdapterList.add(operation.getEmailAdapterEntity());
									}
									emailRepository.saveAll(emailAdapterList);
									repository.save(serviceDefinition);
								}else
									repository.save(serviceDefinition);
							}
							
							
						} catch (IOException e) {
							logger.error("Error processing file content: " + entryName, e);
						}
					} else {
						String destinationPath = rootDirectory + entryName;
						File destinationFile = new File(destinationPath);
						File destinationParentDir = destinationFile.getParentFile();
						destinationParentDir.mkdirs();

						try (OutputStream outputStream = new FileOutputStream(destinationFile)) {
							byte[] buffer = new byte[1024];
							int bytesRead;
							while ((bytesRead = zipInputStream.read(buffer)) != -1) {
								outputStream.write(buffer, 0, bytesRead);
							}
						} catch (IOException e) {
							logger.error("Error processing file: " + entryName, e);
						}
					}
				} else {
					File directory = new File(rootDirectory + zipEntry.getName());
					directory.mkdirs();
				}

				zipEntry = zipInputStream.getNextEntry();
			}
		} catch (IOException e) {
			logger.error("An error occurred while processing the ZIP file." + e.getMessage());
		}

	}

	public Map<String, Resource> exportAPI(String operationID, String downloadFileName) throws Exception {

		Operation operation = operationRepository.getOne(operationID);
		ServiceDefinition service = repository.getOne(operation.getServicedefinition_serviceid());
		// for (Operation operation : service.getOperations()) {
		for (ClassMetadata cm : operation.getClassMetadata()) {
			for (FieldList f : cm.getFieldList()) {
				clearChildFields(f);
			}
		}
		if (service.getServiceType().getType().equalsIgnoreCase("JSON2JSON")) {
			Optional<Json2JsonServiceDefinition> existingJ2jOpr = json2JsonServiceDefinitionRepository
					.findByServiceIdAndOperationId(service.getServiceID(), operationID);
			if (existingJ2jOpr.isPresent()) {
				operation.setJson2JsonServiceDefinition(existingJ2jOpr.get());
			}
		}else if (service.getServiceType().getType().equalsIgnoreCase("JSON2XML")) {
			JsonToXML existingJ2jOpr = jsonToXMLRepository.findByServiceIDAndOperationID(service.getServiceID(), operationID);
			if (existingJ2jOpr!= null) {
				operation.setJsonToXML(existingJ2jOpr);
			}
		}
		if (service.getServiceType().getType().equalsIgnoreCase("EmailAdapter")) {
			EmailAdapterEntity existingEmailOpr = emailRepository.findByServiceIdAndOperationId(service.getServiceID(), operation.getOperationId());
			operation.setEmailAdapterEntity(existingEmailOpr);
		}
		if (service.getServiceType().getType().equalsIgnoreCase("ISOAdapter")) {
			IsoMapping existingIsoOpr = isoMappingRepository.findByServiceIdAndOperationId(service.getServiceID(), operation.getOperationId());
			operation.setIsoMetadata(existingIsoOpr);
		}
		String applicationJarPath = env.getProperty("applicationJarFileLocation");
		String operationFolder = operation.getAppOperationName();
		if (service.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())
				|| service.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2SOAP.getType())) {
			operationFolder = "output";
		}
		String fileName = applicationJarPath + File.separator + service.getName() + "_" + service.getVersion() + "_"
				+ operation.getAppOperationName() + ".json";
		try {
			ObjectMapper obj = new ObjectMapper();
			try (FileOutputStream fout = new FileOutputStream(new File(fileName))) {
				fout.write(obj.writeValueAsBytes(operation));
				fout.flush();
			}
		} catch (Exception e) {
			fileName = applicationJarPath + File.separator + service.getName() + "_" + service.getVersion() + "_"
					+ operation.getAppOperationName() + ".json";
			ObjectMapper obj = new ObjectMapper();
			try (FileOutputStream fout = new FileOutputStream(new File(fileName))) {
				fout.write(obj.writeValueAsBytes(operation));
				fout.flush();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
		return createJarAndChecksumAPI(applicationJarPath, service, operation.getAppOperationName(), operationFolder);
	}

	private Map<String, Resource> createJarAndChecksumAPI(String applicationJarPath, ServiceDefinition service,
			String operationName, String operationFolder) throws Exception {
		String currentTimeStamp = new SimpleDateFormat("ddMMyyyyHHmmss").format(new Date());
		String outputFileName = applicationJarPath + File.separator + service.getName() + "_" + service.getVersion() + "_"
				+ operationName + "_" + currentTimeStamp + ".zip";
		packContentsAPI(applicationJarPath, service.getName(), service.getVersion().toString(), outputFileName,
				operationName, operationFolder);
		String checksum = generateChecksum(outputFileName);
		int lastDotPos = outputFileName.lastIndexOf(".");
		if (lastDotPos >= 0) {
			String checksumFile = outputFileName.substring(0, lastDotPos) + ".md5";
			try (FileOutputStream fout = new FileOutputStream(checksumFile)) {
				fout.write(checksum.getBytes());
			}
		}
		Resource resource = new ByteArrayResource(Files.readAllBytes(Paths.get(applicationJarPath, service.getName()
				+ "_" + service.getVersion() + "_" + operationName + "_" + currentTimeStamp + ".zip")));
		HashMap<String, Resource> returnMap = new HashMap<>();
		returnMap.put(new File(outputFileName).getName(), resource);
		return returnMap;
	}

	private void packContentsAPI(String appFolder, String serviceName, String version, String outFileName,
			String operationName, String operationFolder) throws IOException {
		
		String sourceFolderPath = appFolder + File.separator + serviceName + "_" + version + File.separator + operationName ;
		String destinationZipPath = outFileName;
		createOpeartionZip(sourceFolderPath,destinationZipPath, appFolder,serviceName,version,operationName);
		logger.info("Folder successfully compressed to ZIP.");
	   }
	
	
	
	private  void createOpeartionZip(String sourceFolderPath, String destinationZipPath,String appFolder, String serviceName,
			String version,String operationName) throws IOException {

		try {
			FileOutputStream fos = new FileOutputStream(destinationZipPath);
			ZipOutputStream zos = new ZipOutputStream(fos);
			Path sourcePath = Paths.get(sourceFolderPath);
			if (Files.exists(sourcePath)) {
				String sourceFolderName = sourcePath.getFileName().toString();
				Files.walkFileTree(sourcePath, new SimpleFileVisitor<Path>() {
					public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
						String entryName = sourceFolderName + File.separator + sourcePath.relativize(file).toString();
						zos.putNextEntry(new ZipEntry(entryName));

						FileInputStream fis = new FileInputStream(file.toFile());
						byte[] buffer = new byte[1024];
						int length;
						while ((length = fis.read(buffer)) > 0) {
							zos.write(buffer, 0, length);
						}
						fis.close();
						zos.closeEntry();
						return FileVisitResult.CONTINUE;
					}
				});
			} 

			String newFilePath = appFolder + File.separator + serviceName + "_" + version + "_" + operationName + ".json";
			String newEntryName = serviceName + "_" + version + "_" + operationName + ".json";
			File newFile = new File(newFilePath);

			zos.putNextEntry(new ZipEntry(newEntryName));

			 if (newFile.exists()) {
			        try {
			            ObjectMapper mapper = new ObjectMapper();
			            mapper.enable(SerializationFeature.INDENT_OUTPUT);
			            Object fileContent = readContentFromFile(newFile, mapper);
			            String jsonContent = mapper.writeValueAsString(fileContent);
			            zos.write(jsonContent.getBytes());
			        } catch (IOException e) {
			        	FileInputStream fis = new FileInputStream(newFile);
			            byte[] buffer = new byte[1024];
			            int length;
			            while ((length = fis.read(buffer)) > 0) {
			                zos.write(buffer, 0, length);
			            }
			            fis.close();
			        }
			    }
			    
			    zos.closeEntry();
			    zos.close();
			    fos.close();
			} catch (IOException e) {
			    logger.error("An error occurred.", e);
			}
	}
	 
	private  void createServiceZip(String sourceFolderPath, String destinationZipPath,String appFolder, String serviceName,
			String version) throws IOException {

		try {
			FileOutputStream fos = new FileOutputStream(destinationZipPath);
			ZipOutputStream zos = new ZipOutputStream(fos);
			Path sourcePath = Paths.get(sourceFolderPath);
			if (Files.exists(sourcePath)) {
				Files.walkFileTree(sourcePath, new SimpleFileVisitor<Path>() {
					public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
						String entryName = sourcePath.relativize(file).toString();
						zos.putNextEntry(new ZipEntry(entryName));
						FileInputStream fis = new FileInputStream(file.toFile());
						byte[] buffer = new byte[1024];
						int length;
						while ((length = fis.read(buffer)) > 0) {
							zos.write(buffer, 0, length);
						}
						fis.close();
						zos.closeEntry();
						return FileVisitResult.CONTINUE;
					}
				});
			}
			String newFilePath = appFolder + File.separator + serviceName + "_" + version + ".json";
			String newEntryName = serviceName + "_" + version + ".json";
			File newFile = new File(newFilePath);
			
			zos.putNextEntry(new ZipEntry(newEntryName));
			
			 if (newFile.exists()) {
			        try {
			            ObjectMapper mapper = new ObjectMapper();
			            mapper.enable(SerializationFeature.INDENT_OUTPUT);
			            Object fileContent = readContentFromFile(newFile, mapper);
			            String jsonContent = mapper.writeValueAsString(fileContent);
			            zos.write(jsonContent.getBytes());
			        } catch (IOException e) {
			        	FileInputStream fis = new FileInputStream(newFile);
			            byte[] buffer = new byte[1024];
			            int length;
			            while ((length = fis.read(buffer)) > 0) {
			                zos.write(buffer, 0, length);
			            }
			            fis.close();
			        }
			    }
			    
			    zos.closeEntry();
			    zos.close();
			    fos.close();
			} catch (IOException e) {
			    logger.error("An error occurred.", e);
			}
	}
	
	private static Object readContentFromFile(File file, ObjectMapper mapper) throws IOException {
		return mapper.readValue(file, Object.class);
	}

	public void importAPI(ImportServiceRequest request) throws Exception {
		MultipartFile zipFile = request.getImportServiceFile();
		String zipFileName = zipFile.getOriginalFilename();
		String applicationJarPath = env.getProperty("applicationJarFileLocation");
		StringTokenizer tokenizer = new StringTokenizer(zipFileName, "_");

		String firstToken = tokenizer.nextToken();
		String secondToken = tokenizer.nextToken();

		String name = firstToken + "_" + secondToken;
		String rootDirectory = applicationJarPath + File.separator + name + File.separator;


		String directoryPath = rootDirectory;
		File directory = new File(directoryPath);
		if (!directory.exists()) {
			directory.mkdirs();
		}  

		try (ZipInputStream zipInputStream = new ZipInputStream(zipFile.getInputStream())) {
			ZipEntry zipEntry = zipInputStream.getNextEntry();
			while (zipEntry != null) {
				if (!zipEntry.isDirectory()) {
					String entryName = zipEntry.getName();
					if (entryName.toLowerCase().endsWith(".json") && !entryName.contains("/") && !entryName.contains(File.separator)) {

						StringBuilder fin = new StringBuilder();
						try (BufferedReader br = new BufferedReader(new InputStreamReader(zipInputStream))) {
							String line;
							while ((line = br.readLine()) != null) {
								fin.append(line);
							}
						} catch (IOException e) {
							logger.error("Error reading file content: " + entryName, e);
						}

						ObjectMapper om = new ObjectMapper();
						Operation operation;
						try {

							operation = om.readValue(fin.toString(), Operation.class);

							Optional<ServiceDefinition> service = repository.findById(operation.getServicedefinition_serviceid());
							if (service.isPresent()) {
								ServiceDefinition newEntity = service.get();
								if (newEntity.getServiceType().getType().equalsIgnoreCase("EmailAdapter")) {
									emailRepository.save(operation.getEmailAdapterEntity());
								}
							}
							operationRepository.save(operation);
						} catch (IOException e) {
							logger.error("Error processing file content: " + entryName, e);
						}
					} else {
						String destinationPath = rootDirectory + entryName;
						File destinationFile = new File(destinationPath);
						File destinationParentDir = destinationFile.getParentFile();
						destinationParentDir.mkdirs();

						try (OutputStream outputStream = new FileOutputStream(destinationFile)) {
							byte[] buffer = new byte[1024];
							int bytesRead;
							while ((bytesRead = zipInputStream.read(buffer)) != -1) {
								outputStream.write(buffer, 0, bytesRead);
							}
						} catch (IOException e) {
							logger.error("Error processing file: " + entryName, e);
						}
					}
				} else {
					File directory1 = new File(rootDirectory + zipEntry.getName());
					directory1.mkdirs();
				}
				zipEntry = zipInputStream.getNextEntry();
			}
		} catch (IOException e) {
			logger.error("An error occurred while processing the ZIP file." + e.getMessage() );
		}
	}

	public List<String> listMapFields(String serviceID, String operationID, String className) {
		List<String> mapFieldList = new ArrayList<String>();
		Operation operation = operationRepository.getOne(operationID);
		for (ClassMetadata cm : operation.getClassMetadata()) {
			if (cm.getFqnClassName().equalsIgnoreCase(className)) {
				for (FieldList field : cm.getFieldList()) {
					mapFieldList.add(field.getName());
				}
			}
		}
		return mapFieldList;
	}

	public Map<String, ClassMetadata> getClassMetadatas(String serviceID, String operationID) {
		HashMap<String, ClassMetadata> clsMetadata = new HashMap<String, ClassMetadata>();
		Operation operation = operationRepository.getOne(operationID);
		for (ClassMetadata cm : operation.getClassMetadata()) {
			if (cm.getType() != null && cm.getType().getType().equalsIgnoreCase("Request")
					&& cm.getJsonMapClass() != null && cm.getJsonMapClass().length() > 0) {
				clsMetadata.put("Request", cm);
			}
			if (cm.getType() != null && cm.getType().getType().equalsIgnoreCase("Response")
					&& cm.getJsonMapClass() != null && cm.getJsonMapClass().length() > 0) {
				clsMetadata.put("Response", cm);
			}
		}
		return clsMetadata;
	}

	public List<ServiceDefinition> searchByName(String name) {
		Set<StatusType> statuses = new HashSet<StatusType>();
		statuses.add(StatusType.ACTIVE);
		return repository.findByNameContainsAllIgnoreCaseAndStatusInOrderByCreatedDateDesc(name, statuses);
	}

	public List<ServiceDefinition> searchByServiceType(ServiceType serviceType) {
		Set<StatusType> statuses = new HashSet<StatusType>();
		statuses.add(StatusType.ACTIVE);
		return repository.findByServiceTypeAndStatusInOrderByCreatedDateDesc(serviceType, statuses);
	}

	public List<ServiceDefinition> searchByNameAndServiceType(String name, ServiceType serviceType) {
		Set<StatusType> statuses = new HashSet<StatusType>();
		statuses.add(StatusType.ACTIVE);
		return repository.findByNameContainsAllIgnoreCaseAndServiceTypeAndStatusInOrderByCreatedDateDesc(name,
				serviceType, statuses);
	}

	public Resource getFileFromFileSystem(String serviceID, String fileName, HttpServletResponse response) {
		ServiceDefinition service = repository.getOne(serviceID);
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

	public Set<ChannelOperation> getAllOperations() {
		Set<ChannelOperation> operations = new LinkedHashSet<ChannelOperation>();
		try {
			List<ServiceDefinitionListDTO> services = getAllServices();

			if (services != null && services.size() > 0) {
				for (ServiceDefinitionListDTO serviceDefinition : services) {
					Set<OperationListDTO> servOperations = serviceDefinition.getOperations();
					Set<OperationListDTO> filteredOperations = servOperations.stream().filter(op -> op.getAppOperationName() != null).collect(Collectors.toSet());

					for (OperationListDTO filteredOperation : filteredOperations) {
						ChannelOperation channelOperation = new ChannelOperation();
						channelOperation.setOperationId(filteredOperation.getOperationId());
						channelOperation.setOperationName(filteredOperation.getName());
						channelOperation.setServiceId(serviceDefinition.getServiceID());
						channelOperation.setServiceName(serviceDefinition.getName());
						channelOperation.setApiName(filteredOperation.getApiName());
						channelOperation.setAppOperationName(filteredOperation.getAppOperationName());
						channelOperation.setVersion(serviceDefinition.getVersion());
						channelOperation.setDisplayAPIName(filteredOperation.getApiName() + " (" + serviceDefinition.getName() + "_" + serviceDefinition.getVersion() + ")");
						operations.add(channelOperation);
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return operations;
	}

	public List<Category> getCategories(String channelId) {
		List<Category> categories = new ArrayList<Category>();
		try {
			List<ServiceDefinitionListDTO> services = getAllServices();

			for (ServiceDefinitionListDTO serviceDefinition : services) {
				String category = serviceDefinition.getCategory();

				List<ChannelOperation> operations = getChannelOperation(channelId, serviceDefinition.getServiceID());
				if (operations != null && operations.size() > 0) {
					if (!isCategoryNotExists(categories, category)) {
						Category categoryObj = new Category();
						categoryObj.setName(category);
						categoryObj.setColorCode("#33D8FF");
						Integer id = categoryRepository.findByName(category).getId();
						categoryObj.setId(id);
						categories.add(categoryObj);
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return categories;
	}

	private boolean isCategoryNotExists(List<Category> categories, String category) {
		if (categories != null && categories.size() > 0) {
			for (Category categor : categories) {
				if (categor.getName().equalsIgnoreCase(category)) {
					return true;
				}
			}
		}
		return false;
	}

	public List<APIGroup> getGroups(String channelId) {
		List<APIGroup> groups = new ArrayList<APIGroup>();
		try {
			List<ServiceDefinitionListDTO> services = getAllServices();

			for (ServiceDefinitionListDTO serviceDefinition : services) {
				String categoryName = serviceDefinition.getCategory();
				Category category = categoryRepository.findByName(categoryName);
				String group = serviceDefinition.getModule();

				List<ChannelOperation> operations = getChannelOperation(channelId, serviceDefinition.getServiceID());
				if (operations != null && operations.size() > 0) {
					if (!isGroupNotExists(groups, category.getId(), group)) {
						APIGroup apiGroup = new APIGroup();
						apiGroup.setCategoryId(category.getId());
						apiGroup.setName(group);
						apiGroup.setId(apiGroupRepository.findByNameAndCategoryId(group, category.getId()).getId());
						groups.add(apiGroup);
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return groups;
	}

	private boolean isGroupNotExists(List<APIGroup> groups, Integer categoryId, String group) {
		if (groups != null && groups.size() > 0) {
			for (APIGroup grp : groups) {
				if (grp.getCategoryId().intValue() == categoryId.intValue() && grp.getName().equalsIgnoreCase(group)) {
					return true;
				}
			}
		}
		return false;
	}

	public API getAPIs(String channelId) {
		API api = null;
		List<Catalogue> catalogues = new ArrayList<Catalogue>();
		try {
			List<ServiceDefinitionListDTO> services = getAllServices();

			for (ServiceDefinitionListDTO serviceDefinition : services) {
				String category = serviceDefinition.getCategory();
				String group = serviceDefinition.getModule();

				List<ChannelOperation> operations = getChannelOperation(channelId, serviceDefinition.getServiceID());
				for (ChannelOperation channelOperation : operations) {
					try {
						Operation operation = operationRepository.getOne(channelOperation.getOperationId());

						if (operation != null) {
							if (!isCatalogueExists(operation.getApiName(), catalogues)) {
								Catalogue catalogue = new Catalogue();
								catalogue.setApiKey(channelOperation.getApiKey());

								Category categoryObj = categoryRepository.findByName(category);
								if (categoryObj != null) {
									catalogue.setCategoryId(categoryObj.getId());
									Integer groupId = apiGroupRepository
											.findByNameAndCategoryId(group, categoryObj.getId()).getId();
									catalogue.setGroupId(groupId);
								}

								catalogue.setChannelId(channelId);
								catalogue.setDescription(operation.getApiDescription());

								catalogue.setName(operation.getApiName());
								catalogue.setOperationId(operation.getOperationId());
								catalogue.setOperationName(operation.getName());
								catalogue.setServiceId(channelOperation.getServiceId());
								catalogue.setServiceName(channelOperation.getServiceName());
								catalogue.setId(catalogues.size());

								String adapterType = serviceDefinition.getServiceType().getType();
								String modifiedAdapterType = null;
								if (adapterType != null && (adapterType.equalsIgnoreCase( ServiceType.JSON2SOAP.getType())
										|| adapterType.equalsIgnoreCase("Json2Iso")))
									modifiedAdapterType = "apimanager"; // http://localhost:8093/apigateway/apimanager/v2/api-docs
								else if (adapterType != null && adapterType.equalsIgnoreCase( ServiceType.JSON2XML.getType())) {
									modifiedAdapterType = "jsontoxml";
								} else if (adapterType != null && adapterType.equalsIgnoreCase( ServiceType.JSON2JSON.getType() )) {
									modifiedAdapterType = "jsontojson";
								} else if (adapterType != null && adapterType.equalsIgnoreCase( ServiceType.JSON2DB.getType())) {
									modifiedAdapterType = "jsontodb";
								}
								catalogue.setAdapterType(modifiedAdapterType);

								String requestJson  =  getRequestJson (adapterType, operation.getOperationId());

								System.out.println("Hi Naresh == requestJson == "+requestJson);
								OperationMapping operationMapping = operationMappingRepository
										.findByOperationIdAndServiceId(operation.getOperationId(),
												operation.getServicedefinition_serviceid());
								if (operationMapping != null) {
									catalogue.setRequestJson(operationMapping.getRequestJsonData());
								}
								String swaggerJson = createSwaggerJson(adapterType, modifiedAdapterType,
										operationMapping, channelOperation.getServiceName(),
										operation.getAppOperationName(), serviceDefinition.getVersion());
								catalogue.setSwaggerLink(swaggerJson);

//								catalogue.setSwaggerLink(yamlConfig.getApiGatewayUrl()+catalogue.getAdapterType()+"/execute");
//								catalogue.setSwaggerLink(yamlConfig.getApiGatewayUrl()+catalogue.getAdapterType()+"-service");
								catalogue.setTokenUrl(yamlConfig.getApiTokenUrl());
								catalogue.setApiKey(channelOperation.getApiKey());
								catalogue.setClientId(channelOperation.getChannel().getClientId());
								catalogue.setClientSecret(channelOperation.getChannel().getClientSecretRaw());
								catalogue.setExpiryDate(channelOperation.getExpirationDate().toString());

								catalogues.add(catalogue);
							}
						}
					} catch (Exception e) {
						logger.error("Operation not found");
					}
				}
			}

			if (catalogues.size() > 0) {
				api = new API();
				api.setCount(catalogues.size());
				api.setData(catalogues);
			}

		} catch (Exception e) {
			e.printStackTrace();
		}

		return api;
	}

	private boolean isCatalogueExists(String apiName, List<Catalogue> catalogues) {
		if (catalogues != null && catalogues.size() > 0) {
			for (Catalogue catalogue : catalogues) {
				if (catalogue.getName().equalsIgnoreCase(apiName))
					return true;
			}
		}
		return false;
	}

	public AvailableAPIs getApiOperations(String channelName) {
		AvailableAPIs availableAPIs = null;
		try {
			List<ServiceDefinitionListDTO> services = getAllServices();
			List<ServiceChannel> channels = channelService.getAllChannels();
			Map<String, List<String>> categoryModules = getCategoryModules(services);

			Set<String> categories = categoryModules.keySet();
			for (String category : categories) {
				List<String> modules = categoryModules.get(category);
				for (String module : modules) {
					ServiceDefinitionListDTO serviceDefinition = getServiceDefinition(services, category, module); 
					if (serviceDefinition != null) {
						ServiceChannel channel = getServiceChannel(channelName, channels); // Get service channel definition by channel name
						List<ChannelOperation> channelOperations = getChannelOperation(channel.getId(),
								serviceDefinition.getServiceID()); // get operations of channel with matched service id
						availableAPIs = getAvailableAPIs(availableAPIs, channelOperations, category, module);
					}
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
		}

		return availableAPIs;
	}

	private AvailableAPIs getAvailableAPIs(AvailableAPIs availableAPIs, List<ChannelOperation> channelOperations,
			String category, String module) {
		if (channelOperations != null && channelOperations.size() > 0) {

			if (availableAPIs == null)
				availableAPIs = new AvailableAPIs();

			for (ChannelOperation channelOperation : channelOperations) {
				ServiceOperation serviceOperation = buildServiceOperation(channelOperation);
				if (serviceOperation != null) {
					List<ServiceCategory> categories = availableAPIs.getServiceCategories();
					if (categories.size() > 0) {
						ServiceCategory serviceCategory = getServiceCategory(categories, category);
						if (serviceCategory != null) {
							List<ServiceModule> serviceModules = serviceCategory.getModules();
							if (serviceModules.size() > 0) {
								ServiceModule serviceModule = getServiceModule(serviceModules, module);
								if (serviceModule != null) {
									List<ServiceOperation> serviceOperations = serviceModule.getOperations();
									if (serviceOperations.size() > 0) {
										ServiceOperation servOperation = getSeviceOperation(serviceOperations,
												serviceOperation);
										if (servOperation == null) {
											updateOperations(serviceOperations, serviceOperation);
										}
									} else {
										updateOperations(serviceOperations, serviceOperation);
									}
								} else {
									updateModules(module, category, serviceOperation, serviceModules);
								}
							} else {
								updateModules(module, category, serviceOperation, serviceModules);
							}
						} else {
							updateCategory(module, category, serviceOperation, categories);
						}
					} else {
						updateCategory(module, category, serviceOperation, categories);
					}
				}
			}
		}
		return availableAPIs;
	}

	private ServiceOperation getSeviceOperation(List<ServiceOperation> serviceOperations,
			ServiceOperation serviceOperation) {
		ServiceOperation sOperation = null;

		for (ServiceOperation sOp : serviceOperations) {
			if (sOp.equals(serviceOperation)) {
				sOperation = sOp;
				break;
			}
		}

		return sOperation;
	}

	private void updateOperations(List<ServiceOperation> serviceOperations, ServiceOperation serviceOperation) {
		serviceOperations.add(serviceOperation);

	}

	private ServiceModule getServiceModule(List<ServiceModule> serviceModules, String module) {
		ServiceModule serviceModule = null;

		try {
			if (serviceModules != null && serviceModules.size() > 0) {
				for (ServiceModule servModule : serviceModules) {
					if (module.equalsIgnoreCase(servModule.getName())) {
						serviceModule = servModule;
						break;
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return serviceModule;

	}

	public void updateCategory(String module, String category, ServiceOperation serviceOperation,
			List<ServiceCategory> categories) {

		ServiceModule serviceModule = new ServiceModule();
		serviceModule.setName(module);
		serviceModule.setOperations(Arrays.asList(serviceOperation));

		ServiceCategory serviceCategory = new ServiceCategory();
		serviceCategory.setName(category);
		serviceCategory.getModules().add(serviceModule);

		categories.add(serviceCategory);
	}

	public void updateModules(String module, String category, ServiceOperation serviceOperation,
			List<ServiceModule> modules) {

		ServiceModule serviceModule = new ServiceModule();
		serviceModule.setName(module);
		serviceModule.setOperations(Arrays.asList(serviceOperation));

		modules.add(serviceModule);
	}

	private ServiceCategory getServiceCategory(List<ServiceCategory> categories, String category) {
		ServiceCategory serviceCategory = null;

		try {
			if (categories != null && categories.size() > 0) {
				for (ServiceCategory servCategory : categories) {
					if (category.equalsIgnoreCase(servCategory.getName())) {
						serviceCategory = servCategory;
						break;
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return serviceCategory;
	}

	private ServiceOperation buildServiceOperation(ChannelOperation channelOperation) {
		ServiceOperation serviceOperation = null;

		try {
			if (channelOperation != null) {
				serviceOperation = new ServiceOperation();
				serviceOperation.setChannelId(channelOperation.getChannel().getId());
				serviceOperation.setApiKey(channelOperation.getApiKey());
				serviceOperation.setOperationId(channelOperation.getOperationId());
				serviceOperation.setOperationName(channelOperation.getOperationName());
				serviceOperation.setServiceId(channelOperation.getServiceId());
				serviceOperation.setServiceName(channelOperation.getServiceName());

			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return serviceOperation;
	}

	private List<ChannelOperation> getChannelOperation(String channelId, String serviceID) {
		List<ChannelOperation> channelOperations = new ArrayList<ChannelOperation>();
		try {
			channelOperations = channelOperationService.getChannelOperations(channelId).stream()
					.filter(channel -> channel.getServiceId().equalsIgnoreCase(serviceID)).collect(Collectors.toList());
		} catch (Exception e) {
			e.printStackTrace();
		}

		return channelOperations;
	}

	public ServiceChannel getServiceChannel(String channelName, List<ServiceChannel> channels) {
		ServiceChannel serviceChannel = null;

		try {
			Optional<ServiceChannel> optionalChannel = channels.stream()
					.filter(channel -> channel.getChannelName().equalsIgnoreCase(channelName)).findFirst();
			if (optionalChannel.isPresent())
				serviceChannel = optionalChannel.get();

		} catch (Exception e) {
			e.printStackTrace();
		}

		return serviceChannel;
	}

	public Map<String, List<String>> getCategoryModules(List<ServiceDefinitionListDTO> services) {
		Map<String, List<String>> categoryModules = new HashMap<String, List<String>>();

		try {
			for (ServiceDefinitionListDTO serviceDefinition : services) {
				String category = serviceDefinition.getCategory();
				String module = serviceDefinition.getModule();

				if (categoryModules.get(category) != null) {
					List<String> modules = categoryModules.get(category);
					for (String categoryModule : modules) {
						if (categoryModule != null && modules.size() > 0 && !modules.contains(module)) {
							modules.add(module);
						}
					}
				} else {
					categoryModules.put(category, Arrays.asList(module));
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return categoryModules;
	}

	public ServiceDefinition getServiceDefinition(List<ServiceDefinition> services, String serviceId) {
		ServiceDefinition serviceDefinition = null;

		try {
			Optional<ServiceDefinition> optionalServiceDef = services.stream()
					.filter(serviceDef -> serviceDef.getServiceID().equalsIgnoreCase(serviceId)).findFirst();
			if (optionalServiceDef.isPresent()) {
				serviceDefinition = optionalServiceDef.get();
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return serviceDefinition;
	}

	public ServiceDefinitionListDTO getServiceDefinition(List<ServiceDefinitionListDTO> services, String category, String module) {
		ServiceDefinitionListDTO serviceDefinition = null;

		try {
			Optional<ServiceDefinitionListDTO> optionalServiceDef = services.stream().filter(serviceDef -> (serviceDef.getCategory().equalsIgnoreCase(category)	&& serviceDef.getModule().equalsIgnoreCase(module))).findFirst();
			if (optionalServiceDef.isPresent()) {
				serviceDefinition = optionalServiceDef.get();
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return serviceDefinition;
	}

	private ClassMetadata createOperationSchemaMapping(String requestJSONLocation, String responseJSONLocation,
			String operationId, String serviceID) {
		ClassMetadata cm = new ClassMetadata();
		try {
			OperationMapping mapping = operationMappingRepository.findByOperationIdAndServiceId(operationId, serviceID);
			if (mapping == null) {
				mapping = new OperationMapping();
				mapping.setOperationId(operationId);
				mapping.setServiceId(serviceID);
			}

			if (!StringUtils.isBlank(requestJSONLocation)) {
				String requestFileName = FilenameUtils.getBaseName(requestJSONLocation);
				if (!StringUtils.isBlank(requestFileName)) {
					String requestData = FileUtils.readFileToString(new File(requestJSONLocation),
							StandardCharsets.UTF_8);
					if (requestData != null) {
						cm.getAdditionalProperties().put("requestFileName", requestFileName);
						cm.getAdditionalProperties().put("requestData", requestData);

						mapping.setRequestJsonData(requestData);
						mapping.setRequestJsonName(requestFileName);
					}
				}
			}

			if (!StringUtils.isBlank(responseJSONLocation)) {
				String responseFileName = FilenameUtils.getBaseName(responseJSONLocation);
				if (!StringUtils.isBlank(responseFileName)) {
					String responseData = FileUtils.readFileToString(new File(responseJSONLocation),
							StandardCharsets.UTF_8);
					if (responseData != null) {
						cm.getAdditionalProperties().put("responseFileName", responseFileName);
						cm.getAdditionalProperties().put("responseData", responseData);

						mapping.setResponseJsonData(responseData);
						mapping.setResponseJsonName(responseFileName);
					}
				}
			}

			operationMappingRepository.saveAndFlush(mapping);
		} catch (Exception e) {
			logger.error(
					"Failed to store operation and schema files mapping for serviceId = {}, operation {}. Reason - {} ",
					serviceID, operationId, e);
		}
		return cm;
	}

	private ClassMetadata createOperationSchemaMappingXML(String requestJSONLocation, String responseJSONLocation,
			String operationId, String serviceID) {
		ClassMetadata cm = new ClassMetadata();
		try {
			OperationMapping mapping = operationMappingRepository.findByOperationIdAndServiceId(operationId, serviceID);
			if (mapping == null) {
				mapping = new OperationMapping();
				mapping.setOperationId(operationId);
				mapping.setServiceId(serviceID);
			}

			if (!StringUtils.isBlank(requestJSONLocation)) {
				String requestFileName = FilenameUtils.getBaseName(requestJSONLocation);
				if (!StringUtils.isBlank(requestFileName)) {
					String requestData = FileUtils.readFileToString(new File(requestJSONLocation),
							StandardCharsets.UTF_8);
					if (requestData != null) {
						cm.getAdditionalProperties().put("requestFileName", requestFileName);
						cm.getAdditionalProperties().put("requestData", requestData);

						mapping.setRequestJsonData(requestData);
						mapping.setRequestJsonName(requestFileName);
					}
				}
			}

			if (!StringUtils.isBlank(responseJSONLocation)) {
				String responseFileName = FilenameUtils.getBaseName(responseJSONLocation);
				if (!StringUtils.isBlank(responseFileName)) {
					String responseData = FileUtils.readFileToString(new File(responseJSONLocation),
							StandardCharsets.UTF_8);
					if (responseData != null) {
						cm.getAdditionalProperties().put("responseFileName", responseFileName);
						cm.getAdditionalProperties().put("responseData", responseData);

						// mapping.setResponseJsonData( responseData );
						mapping.setResponseJsonName(responseFileName);
					}
				}
			}

			operationMappingRepository.saveAndFlush(mapping);
		} catch (Exception e) {
			logger.error(
					"Failed to store operation and schema files mapping for serviceId = {}, operation {}. Reason - {} ",
					serviceID, operationId, e);
		}
		return cm;
	}

	public HashMap<String, ClassMetadata> updateOperationResponseMapping(String serviceId, String operationId,
			String responseMapping) {
		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();
		ClassMetadata cm = new ClassMetadata();
		try {
			if (responseMapping != null) {
				ServiceDefinition serviceDefinition = repository.findById(serviceId).get();
				Optional<Operation> updateOperationEntity = operationRepository.findById(operationId);
				if (serviceDefinition != null && updateOperationEntity.isPresent()) {
					Operation updateEntity = updateOperationEntity.get();
					JSONObject jsonObject = (JSONObject) jsonParser.parse(responseMapping);
					if (Objects.isNull(updateEntity.getManualMapping()) || !updateEntity.getManualMapping()) {
						String applicationJarPath = env.getProperty("applicationJarFileLocation");
						persistFiles(applicationJarPath, serviceDefinition.getName(), serviceDefinition.getVersion(),
								updateEntity.getName(), jsonObject.get("sourceResponseFileData").toString(),
								jsonObject.get("sourceResponseFileName").toString());
						persistFiles(applicationJarPath, serviceDefinition.getName(), serviceDefinition.getVersion(),
								updateEntity.getName(), jsonObject.get("destinationResponseFileData").toString(),
								jsonObject.get("destinationResponseFileName").toString());
					} else {

						if (serviceDefinition.getServiceType().equals(ServiceType.JSON2JSON)) {
							Optional<Json2JsonServiceDefinition> existingJ2jOpr = json2JsonServiceDefinitionRepository
									.findByServiceIdAndOperationId(serviceDefinition.getServiceID(), operationId);
							Json2JsonServiceDefinition json2JsonServiceDefinition = existingJ2jOpr.get();
							if (Objects.isNull(json2JsonServiceDefinition)) {
								json2JsonServiceDefinition = new Json2JsonServiceDefinition();
								json2JsonServiceDefinition.setId(UUID.randomUUID().toString());
							}

							json2JsonServiceDefinition.setResMapping(jsonObject.get("mapping").toString());
							updateEntity.setJson2JsonServiceDefinition(json2JsonServiceDefinition);
							operationRepository.save(updateEntity);
						} else if (serviceDefinition.getServiceType().equals(ServiceType.JSON2XML)) {
							JsonToXML j2x = jsonToXMLRepository.findByServiceIDAndOperationID(serviceId, operationId);
							j2x.setResMapping(jsonObject.get("mapping").toString());
							jsonToXMLRepository.save(j2x);
						} else if (serviceDefinition.getServiceType().equals(ServiceType.JSON2ISO)) {
							IsoMapping isoMapping = isoMappingRepository.findByServiceIdAndOperationId( serviceDefinition.getServiceID(), operationId);
							isoMapping.setResMapping( jsonObject.get("mapping").toString());
							isoMappingRepository.save(isoMapping);
						}else if (serviceDefinition.getServiceType().equals(ServiceType.JSON2DB)) {
							updateEntity.setResMapping( jsonObject.get("mapping").toString());
							operationRepository.save(updateEntity);
						}
					}
					cm.getAdditionalProperties().put("saveResponseMappingStatus", true);
					returnData.put("operationInfo", cm);

					if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2JSON.getType())) {
						cacheClearTask.removeServiceDetails(serviceDefinition.getName(), ServiceType.JSON2JSON.getType());
					}
					if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
						cacheClearTask.removeServiceDetails(serviceDefinition.getName(), ServiceType.JSON2ISO.getType());
					}
					if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2XML.getType())) {
						cacheClearTask.removeServiceDetails(serviceDefinition.getName(), ServiceType.JSON2XML.getType());
					}
				}
			}
		} catch (Exception e) {
			cm.getAdditionalProperties().put("saveResponseMappingStatus", false);
			returnData.put("operationInfo", cm);
			logger.error("Failed to update operation and response mapping for serviceId = {}, operation {}. Reason - {} ", serviceId, operationId, e);
		}
		return returnData;
	}

	public HashMap<String, ClassMetadata> updateOperationRequestMapping(String serviceId, String operationId, String requestMapping) {
		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();
		ClassMetadata cm = new ClassMetadata();
		try {
			if (requestMapping != null) {
				ServiceDefinition serviceDefinition = repository.findById(serviceId).get();
				Optional<Operation> updateOperationEntity = operationRepository.findById(operationId);
				if (serviceDefinition != null && updateOperationEntity.isPresent()) {
					Operation updateEntity = updateOperationEntity.get();
					JSONObject jsonObject = (JSONObject) jsonParser.parse(requestMapping);
					if (Objects.isNull(updateEntity.getManualMapping()) || !updateEntity.getManualMapping()) {
						String applicationJarPath = env.getProperty("applicationJarFileLocation");
						persistFiles(applicationJarPath, serviceDefinition.getName(), serviceDefinition.getVersion(),
								updateEntity.getName(), jsonObject.get("sourceRequestFileData").toString(),
								jsonObject.get("sourceRequestFileName").toString());
						persistFiles(applicationJarPath, serviceDefinition.getName(), serviceDefinition.getVersion(),
								updateEntity.getName(), jsonObject.get("destinationRequestFileData").toString(),
								jsonObject.get("destinationRequestFileName").toString());
					} else {
						if (serviceDefinition.getServiceType().equals(ServiceType.JSON2JSON)) {
							Optional<Json2JsonServiceDefinition> existingJ2jOpr = json2JsonServiceDefinitionRepository.findByServiceIdAndOperationId(serviceDefinition.getServiceID(), operationId);
							Json2JsonServiceDefinition json2JsonServiceDefinition = existingJ2jOpr.get();
							if (Objects.isNull(json2JsonServiceDefinition)) {
								json2JsonServiceDefinition = new Json2JsonServiceDefinition();
								json2JsonServiceDefinition.setId(UUID.randomUUID().toString());
							}
							json2JsonServiceDefinition.setReqMapping(jsonObject.get("mapping").toString());
							updateEntity.setJson2JsonServiceDefinition(json2JsonServiceDefinition);
						} else if (serviceDefinition.getServiceType().equals(ServiceType.JSON2XML)) {
							JsonToXML j2x = jsonToXMLRepository.findByServiceIDAndOperationID(serviceId, operationId);
							j2x.setReqMapping(jsonObject.get("mapping").toString());
							jsonToXMLRepository.save(j2x);
						} else if (serviceDefinition.getServiceType().equals(ServiceType.JSON2ISO)) {
							IsoMapping isoMapping = isoMappingRepository.findByServiceIdAndOperationId( serviceDefinition.getServiceID(), operationId);
							isoMapping.setReqMapping(jsonObject.get("mapping").toString());
							isoMappingRepository.save(isoMapping);
						}else if (serviceDefinition.getServiceType().equals(ServiceType.JSON2DB)) {
							updateEntity.setReqMapping(jsonObject.get("mapping").toString());
						}
					}
					operationRepository.save(updateEntity);
					cm.getAdditionalProperties().put("saveRequestMappingStatus", true);
					returnData.put("operationInfo", cm);
				}
				if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2JSON.getType())) {
					cacheClearTask.removeServiceDetails(serviceDefinition.getName(), ServiceType.JSON2JSON.getType());
				}
				if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2ISO.getType())) {
					cacheClearTask.removeServiceDetails(serviceDefinition.getName(), ServiceType.JSON2ISO.getType());
				}
				if (serviceDefinition.getServiceType().getType().equalsIgnoreCase(ServiceType.JSON2XML.getType())) {
					cacheClearTask.removeServiceDetails(serviceDefinition.getName(), ServiceType.JSON2XML.getType());
				}
			}
		} catch (Exception e) {
			cm.getAdditionalProperties().put("saveRequestMappingStatus", true);
			returnData.put("operationInfo", cm);
			logger.error("Failed to update operation and request mapping for serviceId = {}, operation {}. Reason - {} ", serviceId, operationId, e);
		}
		return returnData;
	}

	public OperationDTO getOperation(String operationId) {
		OperationDTO operationDTO = null;
		Optional<Operation> operationEntity = operationRepository.findById(operationId);
		
		if (operationEntity.isPresent()) {
			Operation operation = operationEntity.get();

			ObjectMapper mapper = new ObjectMapper();
			mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
			mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
			operationDTO = mapper.convertValue(operation, OperationDTO.class);
			
			ServiceDefinition service = repository.findById(operationDTO.getServicedefinition_serviceid()).get();

			operationDTO.setServicedefinition_serviceid(operationDTO.getServicedefinition_serviceid());
			if (service.getServiceType().equals(ServiceType.JSON2JSON)) {
				Optional<Json2JsonServiceDefinition> optJson2Json = json2JsonServiceDefinitionRepository
						.findByServiceIdAndOperationId(service.getServiceID(), operationId);
				if (optJson2Json.isPresent()) {
					Json2JsonServiceDefinition j2j = optJson2Json.get();
					Json2JsonServiceDefinitionDTO j2jDTO = mapper.convertValue(j2j, Json2JsonServiceDefinitionDTO.class);
					
					operationDTO.setJson2JsonServiceDefinition(j2jDTO);
					
					ClassMetadataDTO cm = operationFilesDataAsCM(service.getServiceID(), j2jDTO.getOperationId(),
							service.getName(), service.getVersion(), j2jDTO.getName(), j2jDTO.getSourceRequestFileName(),
							j2jDTO.getDestinationRequestFileName(), j2jDTO.getSourceResponseFileName(),
							j2jDTO.getDestinationResponseFileName());
					cm.getAdditionalProperties().put("serviceType", service.getServiceType());
					operationDTO.getClassMetadata().add(cm);
				}
			} else if (service.getServiceType().equals(ServiceType.JSON2XML)) {
				JsonToXML j2x = jsonToXMLRepository.findByServiceIDAndOperationID(service.getServiceID(), operationId);
				if (j2x != null) {
					ClassMetadataDTO cm = operationFilesDataAsCM(service.getServiceID(), j2x.getOperationID(),
							service.getName(), service.getVersion(), operationDTO.getName(),
							j2x.getSourceRequestFileName(), j2x.getDestinationRequestFileName(),
							j2x.getSourceResponseFileName(), j2x.getDestinationResponseFileName());
					cm.getAdditionalProperties().put("jsonToXML", j2x);
					cm.getAdditionalProperties().put("serviceType", service.getServiceType());
					operationDTO.getClassMetadata().add(cm);
				}
			}  else if (service.getServiceType().equals(ServiceType.JSON2ISO)) {
				IsoMapping isoMapping = isoMappingRepository.findByServiceIdAndOperationId(service.getServiceID(), operationId);
				if (isoMapping != null) {
					ClassMetadataDTO cm = operationFilesDataAsCM(service.getServiceID(), isoMapping.getOperationId(),
							service.getName(), service.getVersion(), operationDTO.getName(),
							operationDTO.getSourceRequestFileName(), operationDTO.getDestinationRequestFileName(),
							operationDTO.getSourceResponseFileName(), operationDTO.getDestinationResponseFileName());
					cm.getAdditionalProperties().put("jsonToISO", isoMapping);
					cm.getAdditionalProperties().put("serviceType", service.getServiceType());
					operationDTO.getClassMetadata().add(cm);
				}
			} else if (service.getServiceType().equals(ServiceType.EMAIL)) {
				EmailAdapterEntity eAE = emailRepository.findByServiceIdAndOperationId(service.getServiceID(),
						operationId);
				if (eAE != null) {
					ClassMetadataDTO cmDTO = operationEmailAdapterDataAsCm(service.getServiceID(), eAE.getOperationId(),
							service.getName(), service.getVersion(), operationDTO.getName(), eAE.getOperationMode(),
							eAE.getNotificationType(), eAE.getHostName(), eAE.getProtocol(), eAE.getEmailUsername(),
							eAE.getEmailPassword(), eAE.getPort(), eAE.getSenderId(), eAE.getEmailSubject(),
							eAE.getEmailSmsBodyFilename());
					cmDTO.getAdditionalProperties().put("serviceType", service.getServiceType());
					operationDTO.getClassMetadata().add(cmDTO);
				}
			}  else if (service.getServiceType().equals(ServiceType.SWIFT)) {
				Optional<SwiftTransferDefinition> eAE = swiftAdapterRepository.findByServiceIdAndOperationId(service.getServiceID(),
						operationId);
				if (eAE != null && eAE.isPresent()) {
					ClassMetadataDTO cmDTO = swiftAdapterAsCm(eAE.get());
					cmDTO.getAdditionalProperties().put("serviceType", service.getServiceType());
					operationDTO.getClassMetadata().add(cmDTO);
				}
			} else if (service.getServiceType().equals(ServiceType.ORCHESTRATION)) {

				List<Object[]> results = orchestrationRepository.retrieveOrchDetails(operationId);
				operationDTO.setOrchestrationEntity(new LinkedHashSet<OrchestrationEntityDTO>());

				for (Object[] arr : results) {
					OrchestrationEntityDTO orchestrationEntityDTO = new OrchestrationEntityDTO();
					orchestrationEntityDTO.setId(arr[0] == null ? 0 : Long.parseLong(arr[0].toString()));
					orchestrationEntityDTO.setServiceId(arr[1] == null ? "" : arr[1].toString());
					orchestrationEntityDTO.setOperationId(arr[2] == null ? "" : arr[2].toString());
					orchestrationEntityDTO.setOrchServiceId(arr[3] == null ? "" : arr[3].toString());
					orchestrationEntityDTO.setOrchOperationId(arr[4] == null ? "" : arr[4].toString());
					orchestrationEntityDTO.setApiSequence(arr[5] == null ? 0 : Integer.parseInt(arr[5].toString()));
					orchestrationEntityDTO.setRetryCount(arr[6] == null ? 0 : Integer.parseInt(arr[6].toString()));
					orchestrationEntityDTO.setProcessLogicFilename(arr[7] == null ? "" : arr[7].toString());
					orchestrationEntityDTO.setServiceName(arr[8] == null ? "" : arr[8].toString() + "_" + arr[9].toString());
					orchestrationEntityDTO.setOperationName(arr[10] == null ? "" : arr[10].toString());
					orchestrationEntityDTO.setPrePostSetlogic(arr[11] == null ? "" : arr[11].toString());
					operationDTO.getOrchestrationEntity().add(orchestrationEntityDTO);
				}
			} else if (service.getServiceType().equals(ServiceType.JSON2DB)) {
				DatabaseDetails j2db = dbDetailRepository.findByServiceId(service.getServiceID());
				String encryptedPassword = j2db.getDbPassword();
				if (encryptedPassword != null && !encryptedPassword.isEmpty()) {
				    try {
				        j2db.setDbPassword(AESEncryption.decodeText(encryptedPassword));
				    } catch (Exception e) {
				    	logger.error("Error decoding password: " + e.getMessage());
				    }
				} else {
					logger.error("Error: Encrypted password is null or empty.");
				}

				if (j2db != null) {
					ClassMetadataDTO cm = operationFilesDataAsCM(service.getServiceID(), operation.getOperationId(),
							service.getName(), service.getVersion(), operationDTO.getName(),
							operation.getSourceRequestFileName(), operation.getDestinationRequestFileName(),
							operation.getSourceResponseFileName(), operation.getDestinationResponseFileName());
					cm.getAdditionalProperties().put("serviceType", service.getServiceType());
					operationDTO.getClassMetadata().add(cm);
				}
			}
		}
		return operationDTO;
	}

	private ClassMetadataDTO operationFilesDataAsCM(String serviceId, String operationId, String serviceName,
			Double version, String operationName, String sourceRequestFileName, String destinationRequestFileName,
			String sourceResponseFileName, String destinationResponseFileName) {
		String path = env.getProperty("applicationJarFileLocation") + File.separator + serviceName + "_" + version+ File.separator + operationName;
		ClassMetadataDTO cm = new ClassMetadataDTO();
		cm.getAdditionalProperties().put("sourceRequestFileName", sourceRequestFileName);
		cm.getAdditionalProperties().put("destinationRequestFileName", destinationRequestFileName);
		cm.getAdditionalProperties().put("sourceResponseFileName", sourceResponseFileName);
		cm.getAdditionalProperties().put("destinationResponseFileName", destinationResponseFileName);
		cm.getAdditionalProperties().put("serviceId", serviceId);
		cm.getAdditionalProperties().put("operationId", operationId);

		try {
			cm.getAdditionalProperties().put("sourceRequestFileData", (sourceRequestFileName != null && sourceRequestFileName.length() > 0) ? FileUtils.readFileToString( new File(path + File.separator + sourceRequestFileName), StandardCharsets.UTF_8) : null);
		} catch (IOException e) {
			cm.getAdditionalProperties().put("sourceRequestFileData", "");
			logger.info(sourceRequestFileName+" file name not found == "+e.getMessage());
		}
		try {
			cm.getAdditionalProperties().put("destinationRequestFileData",
					(destinationRequestFileName != null && destinationRequestFileName.length() > 0)
							? FileUtils.readFileToString(new File(path + File.separator + destinationRequestFileName),
									StandardCharsets.UTF_8)
							: null);
		} catch (IOException e) {
			cm.getAdditionalProperties().put("destinationRequestFileData", "");
			logger.info(destinationRequestFileName+" file name not found == "+e.getMessage());
		}
		try {
			cm.getAdditionalProperties().put("sourceResponseFileData",
					(sourceResponseFileName != null && sourceResponseFileName.length() > 0)
							? FileUtils.readFileToString(new File(path + File.separator + sourceResponseFileName),
									StandardCharsets.UTF_8)
							: null);
		} catch (IOException e) {
			cm.getAdditionalProperties().put("sourceResponseFileData", "");
			logger.info(sourceResponseFileName+" file name not found == "+e.getMessage());
		}
		try {
			cm.getAdditionalProperties().put("destinationResponseFileData",
					(destinationResponseFileName != null && destinationResponseFileName.length() > 0 )
							? FileUtils.readFileToString(new File(path + File.separator + destinationResponseFileName),
									StandardCharsets.UTF_8)
							: null);
		} catch (IOException e) {
			cm.getAdditionalProperties().put("destinationResponseFileData", "");
			logger.info(destinationResponseFileName+" file name not found == "+e.getMessage());
		}
		return cm;
	}

	public void deleteOperation(String id) {
		operationRepository.deleteById(id);
	}

	private String createSwaggerJson(String adapterType, String serviceType, OperationMapping operationMapping,
			String serviceName, String operationName, Double versionNumber) {
		String json = null;
		try {
			logger.info("Creation of Swagger JSON is in progress....");
			String requestFtlFileName = servicesConfig.getTemplate();
			if (requestFtlFileName != null) {
				logger.info("AdapterType = {}, Service Name = {}, Operation Name = {}, Version = {}, Swagger ftl = {}",
						adapterType, serviceName, operationName, requestFtlFileName, versionNumber);

				// Load headers
				String headers = servicesConfig.getHeaders().get(adapterType.toLowerCase());
				if (headers != null) {
					headers = headers.replace(Constants.SERVICE_NAME, serviceName)
							.replace(Constants.OPERATION_NAME, operationName)
							.replace(Constants.VERSION_NUMBER, String.valueOf(versionNumber));

					Map<String, Object> data = new HashMap<>();
					data.put(Constants.HOST_WITH_PORT, servicesConfig.getUrl());
					data.put(Constants.SERVICE_TYPE, serviceType);

					if (operationMapping != null) {
						String requestJson = createJson(headers, operationMapping.getRequestJsonData());
						String responseJson = createJson(null, operationMapping.getResponseJsonData());

						if (requestJson != null) {
							data.put(Constants.REQUEST_JSON, requestJson);
							data.put(Constants.RESPONSE_JSON, (responseJson == null ? "" : responseJson));
						}
					}
					json = applyFtl(requestFtlFileName, data);
				} else
					logger.info("Headers for adapter type {} is not found in configuration", adapterType);
			} else
				logger.warn("Couldn't find Swagger template from configuration");
		} catch (Exception e) {
			logger.error(
					"Failed to create Swagger Json for adapter type = {}, operationId = {}, serviceId = {}. Reason - {}",
					adapterType, operationName, serviceName);
		}
		return json;
	}

	private String applyFtl(String ftlFileName, Map<String, Object> data) throws Exception {
		String output = null;
		try {
			if (data != null && !data.isEmpty()) {
				TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build()
						.getStaticModels();
				data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
				output = templateManager.processTemplate(ftlFileName, data);

				// logger.info( "Template output {}" + output );
			}
		} catch (Exception e) {
			logger.error("Failed to process ftl {} file for request json {}. Reason - {}", ftlFileName, data, e);
		}
		return output;
	}

	@SuppressWarnings("unchecked")
	public String createJson(String headers, String payload) throws ParseException {
		JSONObject requestJson = new JSONObject();
		try {
			JSONObject payloadJson = (JSONObject) jsonParser.parse(payload);
			if (headers != null) {
				JSONObject headersJson = (JSONObject) jsonParser.parse(headers);
				requestJson.put(Constants.HEADERS, headersJson);
			}
			requestJson.put(Constants.BODY_DETAILS, payloadJson);
		} catch (Exception e) {
			logger.info(e.getMessage());
		}
		return requestJson.toJSONString();
	}

	public String createSwaggerTest(String adapterType, String operationId) {
		String json = null;
		try {
			String requestFtlFileName = "";
			String url = "";
			String noAuthGatewayURL = servicesConfig.getNoAuthGatewayURL();
			String oAuthGatewayURL = servicesConfig.getOAuthGatewayURL();
			String basicAuthGatewayURL = servicesConfig.getBasicAuthGatewayURL();
			List<Object[]> results = null;
			Map<String, Object> data = new HashMap<>();

			if ("JSON2JSON".equals(adapterType)) {
				url = servicesConfig.getJsonURL();
				requestFtlFileName = servicesConfig.getJsonSwaggerTemplate();
				results = operationRepository.retrieveJsonDetails(operationId);
			} else if ("JSON2ISO".equals(adapterType)) {
				url = servicesConfig.getJsonURL();
				requestFtlFileName = servicesConfig.getIsoSwaggerTemplate();
				results = operationRepository.retrieveJsonISODetails(operationId);
			} else if ("ORCHESTRATION".equals(adapterType)) {
				url = servicesConfig.getJsonURL();
				requestFtlFileName = servicesConfig.getOrchestrationSwaggerTemplate();
				results = operationRepository.retrieveJsonDetails(operationId);
			} else if ("JSON2XML".equals(adapterType)) {
				url = servicesConfig.getXmlURL();
				requestFtlFileName = servicesConfig.getXmlSwaggerTemplate();
				results = operationRepository.retrieveXMLDetails(operationId);
			} else if ("JSON2DB".equals(adapterType)) {
				url = servicesConfig.getDbURL();
				requestFtlFileName = servicesConfig.getDbSwaggerTemplate();
				results = operationRepository.retrieveDBDetails(operationId);
			}
			if (results != null && results.size() > 0) {
				Object[] result = results.get(0);

				String serviceName= (result[0] != null ? (String) result[0] : null);
				String operationName = (result[1] != null ? (String) result[1] : null);
				Double version = (result[2] != null ? (Double) result[2] : null);
				
				data.put("SERVICE_NAME", serviceName);
				data.put("OPERATION_NAME", operationName);
				data.put("VERSION", version);

				if ("JSON2JSON".equals(adapterType)) {
					noAuthGatewayURL= noAuthGatewayURL+"/jsontojson/execute/"+serviceName+"/"+operationName+"/"+version;
					oAuthGatewayURL= oAuthGatewayURL+"/jsontojson/execute/"+serviceName+"/"+operationName+"/"+version;
					basicAuthGatewayURL= basicAuthGatewayURL+"/jsontojson/execute/"+serviceName+"/"+operationName+"/"+version;
					data.put("HTTP_METHOD", "POST");
					data.put("REQUEST_JSON", (result[4] != null ? (String) result[4] : null));
					String inputFormatType = (result[5] != null ? (String) result[5] : null);
					if("XMLTOJSON".equals(inputFormatType)) {
						data.put("REQUEST_JSON", "{}");
					}
				} else if ("JSON2ISO".equals(adapterType)) {
					noAuthGatewayURL= noAuthGatewayURL+"/jsontojson/iso/"+serviceName+"/"+operationName+"/"+version;
					oAuthGatewayURL= oAuthGatewayURL+"/jsontojson/iso/"+serviceName+"/"+operationName+"/"+version;
					basicAuthGatewayURL= basicAuthGatewayURL+"/jsontojson/iso/"+serviceName+"/"+operationName+"/"+version;
					data.put("HTTP_METHOD", "POST");
					data.put("REQUEST_JSON", (result[4] != null ? (String) result[4] : null));
				} else if ("ORCHESTRATION".equals(adapterType)) {
					noAuthGatewayURL= noAuthGatewayURL+"/jsontojson/api/"+serviceName+"/"+operationName+"/"+version;
					oAuthGatewayURL= oAuthGatewayURL+"/jsontojson/api/"+serviceName+"/"+operationName+"/"+version;
					basicAuthGatewayURL= basicAuthGatewayURL+"/jsontojson/api/"+serviceName+"/"+operationName+"/"+version;
					data.put("HTTP_METHOD", "POST");
					data.put("REQUEST_JSON", "{}");
				} else if ("JSON2XML".equals(adapterType)) {
					noAuthGatewayURL=noAuthGatewayURL+"/jsontoxml/execute/"+serviceName+"/"+operationName+"/"+version;
					oAuthGatewayURL= oAuthGatewayURL+"/jsontoxml/execute/"+serviceName+"/"+operationName+"/"+version;
					basicAuthGatewayURL= basicAuthGatewayURL+"/jsontoxml/execute/"+serviceName+"/"+operationName+"/"+version;
					data.put("HTTP_METHOD", "POST");
					data.put("REQUEST_JSON", (result[4] != null ? (String) result[4] : null));
				} else if ("JSON2DB".equals(adapterType)) {
					noAuthGatewayURL= noAuthGatewayURL+"/dbadapter/execute/"+serviceName+"/"+operationName+"/"+version;
					oAuthGatewayURL= oAuthGatewayURL+"/dbadapter/execute/"+serviceName+"/"+operationName+"/"+version;
					basicAuthGatewayURL= basicAuthGatewayURL+"/dbadapter/execute/"+serviceName+"/"+operationName+"/"+version;
					data.put("HTTP_METHOD", "POST");
					data.put("REQUEST_JSON", "{\r\n" + "    \"fieldName1\": \"fieldValue1\",\r\n"
							+ "    \"fieldName2\": \"fieldValue2\",\r\n" + "    \"fieldName3\": \"fieldValue3\",\r\n"
							+ "    \"channelType\": \"MOBILEAPP\",\r\n" + "    \"auditRefNo\": \"111111111111\",\r\n"
							+ "    \"userName\": \"Naresh\"\r\n" + "}");
				}
			}

			logger.info("Creation of Swagger JSON is in progress....");

			if (requestFtlFileName != null) {
				logger.info("AdapterType = {}, Swagger ftl = {}", adapterType, requestFtlFileName);
				data.put(Constants.HOST_WITH_PORT, url);
				data.put(Constants.NOAUTH_URL, noAuthGatewayURL);
				data.put(Constants.BASIC_AUTH_URL, basicAuthGatewayURL);
				data.put(Constants.OAUTH_URL, oAuthGatewayURL);
				json = applyFtl(requestFtlFileName, data);
			} else {
				logger.warn("Couldn't find Swagger template from configuration");
			}
		} catch (Exception e) {
			logger.error("Failed to create Swagger Json for adapter type = {}, Reason - {}", adapterType);
		}
		return json;
	}

	private ClassMetadataDTO operationEmailAdapterDataAsCm(String serviceID, String operationId, String serviceName,
			Double version, String operationName, String operationMode, String notificationType, String hostName,
			String protocol, String emailUsername, String emailPassword, String port, String senderId,
			String emailSubject, String emailSmsBodyFilename) {
		ClassMetadataDTO cm = new ClassMetadataDTO();

		cm.getAdditionalProperties().put("operationMode", operationMode);
		cm.getAdditionalProperties().put("notificationType", notificationType);
		cm.getAdditionalProperties().put("hostName", hostName);
		cm.getAdditionalProperties().put("protocol", protocol);
		cm.getAdditionalProperties().put("emailUsername", emailUsername);
		cm.getAdditionalProperties().put("emailPassword", emailPassword);
		cm.getAdditionalProperties().put("port", port);
		cm.getAdditionalProperties().put("senderId", senderId);
		cm.getAdditionalProperties().put("emailSubject", emailSubject);
		cm.getAdditionalProperties().put("emailSmsBodyFilename", emailSmsBodyFilename);
		cm.getAdditionalProperties().put("serviceId", serviceID);
		cm.getAdditionalProperties().put("operationId", operationId);
		return cm;
	}
	
	private ClassMetadataDTO swiftAdapterAsCm(SwiftTransferDefinition swiftEntity) {
		ClassMetadataDTO cm = new ClassMetadataDTO();
		cm.getAdditionalProperties().put("operationMode", "E");
		cm.getAdditionalProperties().put("cronExpression", swiftEntity.getCronExpression());
		cm.getAdditionalProperties().put("serviceId", swiftEntity.getServiceId());
		cm.getAdditionalProperties().put("operationId", swiftEntity.getOperationId());
		cm.getAdditionalProperties().put("sourceType", swiftEntity.getSourceType());
		cm.getAdditionalProperties().put("sourcePattern", swiftEntity.getSourcePattern());
		cm.getAdditionalProperties().put("sourcePath", swiftEntity.getSourcePath());
		cm.getAdditionalProperties().put("sourceBackupPath", swiftEntity.getSourceBackupPath());
		cm.getAdditionalProperties().put("destinationType", swiftEntity.getDestinationType());
		cm.getAdditionalProperties().put("destinationPath", swiftEntity.getDestinationPath());
		cm.getAdditionalProperties().put("destinationPattern", swiftEntity.getDestinationPattern());
		cm.getAdditionalProperties().put("errorFilesPath", swiftEntity.getErrorFilesPath() );
		return cm;
	}

	public ServiceDefinition cloningService(CloningServiceRequest req) throws Exception {
		ServiceDefinition service = repository.getOne(req.getServiceId());
		ServiceDefinition newEntity = new ServiceDefinition();
		Json2JsonServiceDefinition newjsonEntity = new Json2JsonServiceDefinition();
		JsonToXML jsonToXMLEntity = new JsonToXML();
		EmailAdapterEntity adapterEntity = new EmailAdapterEntity();
		List<OrchestrationEntity> orchEntity = new ArrayList<OrchestrationEntity>();

		String applicationJarPath = env.getProperty("applicationJarFileLocation");

		String sourceRequestFileLocation = null, destinationRequestFileLocation = null, sourceResponseFileLocation = null, destinationResponseFileLocation = null;

		newEntity.setServiceID(UUID.randomUUID().toString());
		newEntity.setName(req.getName());
		newEntity.setDescription(req.getName());
		newEntity.setPackageName(service.getPackageName());
		newEntity.setSchemaLocation(service.getSchemaLocation());
		newEntity.setWsdlLocation(service.getWsdlLocation());
		newEntity.setVersion(req.getVersion());
		newEntity.setEndpointURL(service.getEndpointURL());
		newEntity.setRequestJSONclasses(service.getRequestJSONclasses());
		newEntity.setCategory(service.getCategory());
		newEntity.setModule(service.getModule());
		newEntity.setResponseJSONclasses(service.getResponseJSONclasses());
		newEntity.setClasses(service.getClasses());
		//newEntity.setIsoMetadata(service.getIsoMetadata());
		newEntity.setApplicationServiceName(req.getName());
		newEntity.setRequestHeaderClass(service.getRequestHeaderClass());
		newEntity.setResponseHeaderClass(service.getResponseHeaderClass());
		newEntity.setAdditionalProperties(service.getAdditionalProperties());
		newEntity.setSoapVersion(service.getSoapVersion());
		newEntity.setStatus(service.getStatus());
		newEntity.setServiceType(service.getServiceType());
		newEntity.setBackendSystem(service.getBackendSystem());
		newEntity.setEnrichmentEnabled(service.isEnrichmentEnabled());
		newEntity.setDataSourceName(service.getDataSourceName());
		newEntity.setDbDriverName(service.getDbDriverName());
		newEntity.setDbPassword(service.getDbPassword());
		newEntity.setDbType(service.getDbType());
		newEntity.setDbURL(service.getDbURL());
		newEntity.setCreatedBy(service.getCreatedBy());
		newEntity.setCreatedDate(new Date());
		newEntity.setOperations(new HashSet<Operation>());

		if (newEntity.getServiceType().equals(ServiceType.JSON2DB)) {
			try {
				DatabaseDetails dbData = dbDetailRepository.findByServiceId(service.getServiceID());

				DatabaseDetails dbDetails = new DatabaseDetails();
				dbDetails.setId(UUID.randomUUID().toString());
				dbDetails.setServiceId(newEntity.getServiceID());
				dbDetails.setDatabaseDriverName(dbData.getDatabaseDriverName());
				dbDetails.setDbPassword(dbData.getDbPassword());
				dbDetails.setDatabaseType(dbData.getDatabaseType());
				dbDetails.setDatabaseUrl(dbData.getDatabaseUrl());
				dbDetails.setDatabaseUserName(dbData.getDatabaseUserName());
				dbDetailRepository.save(dbDetails);

				logger.info("saved JSON2DB");
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

		for (Operation operation : service.getOperations()) {
			Operation newOperation = new Operation();
			String generateOperationId = UUID.randomUUID().toString();
			newOperation.setOperationId(generateOperationId);
			newOperation.setServicedefinition_serviceid(newEntity.getServiceID());
			newOperation.setApiName(operation.getApiName());
			newOperation.setAppOperationName(operation.getAppOperationName());
			newOperation.setApiDescription(operation.getApiDescription());
			newOperation.setName(operation.getName());
			newOperation.setQuery(operation.getQuery());
			newOperation.setPrePostSetdata(operation.getPrePostSetdata());
			newEntity.getOperations().add(newOperation);

			if (newEntity.getServiceType().equals(ServiceType.JSON2JSON)) {
				Json2JsonServiceDefinition jsonData = new Json2JsonServiceDefinition();
				try {
					Optional<Json2JsonServiceDefinition> json = json2JsonServiceDefinitionRepository
							.findByServiceIdAndOperationId(service.getServiceID(), operation.getOperationId());
					jsonData = json.get();
					newjsonEntity.setId(UUID.randomUUID().toString());
					newjsonEntity.setServiceId(newEntity.getServiceID());
					newjsonEntity.setOperationId(generateOperationId);
					newjsonEntity.setName(jsonData.getName());
					newjsonEntity.setDescription(jsonData.getDescription());
					newjsonEntity.setProviderCallbackUrl(jsonData.getProviderCallbackUrl());
					newjsonEntity.setTargerEnvironment(jsonData.getTargerEnvironment());
					newjsonEntity.setContentType(jsonData.getContentType());
					newjsonEntity.setRequestUrl(jsonData.getRequestUrl());
					newjsonEntity.setTokenUrl(jsonData.getTokenUrl());
					newjsonEntity.setHttpMethod(jsonData.getHttpMethod());
					newjsonEntity.setStatus(jsonData.getStatus());
					newjsonEntity.setRequestBody(jsonData.getRequestBody());
					newjsonEntity.setQueryParams(jsonData.getQueryParams());
					newjsonEntity.setPathParams(jsonData.getPathParams());
					newjsonEntity.setTokenHeaders(jsonData.getTokenHeaders());
					newjsonEntity.setRequestHeaders(jsonData.getRequestHeaders());
					newjsonEntity.setFormUrlEncodedFields(jsonData.getFormUrlEncodedFields());
					newjsonEntity.setUserId(jsonData.getUserId());
					newjsonEntity.setPassword(jsonData.getPassword());
					newjsonEntity.setVersion(jsonData.getVersion());
					newjsonEntity.setApiName(jsonData.getApiName());
					newjsonEntity.setApiDescription(jsonData.getApiDescription());
					newjsonEntity.setSourceRequestFileName(jsonData.getSourceRequestFileName());
					newjsonEntity.setDestinationRequestFileName(jsonData.getDestinationRequestFileName());
					newjsonEntity.setSourceResponseFileName(jsonData.getSourceResponseFileName());
					newjsonEntity.setDestinationResponseFileName(jsonData.getDestinationResponseFileName());
					newjsonEntity.setOperationMode(jsonData.getOperationMode());
					newjsonEntity.setPrePostSetdata(jsonData.getPrePostSetdata());
					newjsonEntity.setDrServiceUrl(jsonData.getDrServiceUrl());
					newjsonEntity.setDrTokenURL(jsonData.getDrTokenURL());
					newjsonEntity.setEnableDRURL(jsonData.getEnableDRURL());
					newjsonEntity.setDbParams(jsonData.getDbParams());
					newjsonEntity.setCreatedDate(new Date());
					newjsonEntity.setCreatedBy(jsonData.getCreatedBy());
					newjsonEntity.setUpdatedDate(new Date());
					newjsonEntity.setModifiedBy(jsonData.getModifiedBy());

					json2JsonServiceDefinitionRepository.save(newjsonEntity);

					logger.info("saved JSON2JSON");

					if (jsonData.getSourceRequestFileName() != null) {
						sourceRequestFileLocation = copingFilesJsonToXMLService(applicationJarPath, service.getName(),
								service.getVersion(), newOperation.getName(), jsonData.getSourceRequestFileName(),
								newEntity.getName(), newEntity.getVersion());
					}
					if (jsonData.getDestinationRequestFileName() != null) {
						destinationRequestFileLocation = copingFilesJsonToXMLService(applicationJarPath,
								service.getName(), service.getVersion(), newOperation.getName(),
								jsonData.getDestinationRequestFileName(), newEntity.getName(), newEntity.getVersion());
					}
					if (jsonData.getSourceResponseFileName() != null) {
						sourceResponseFileLocation = copingFilesJsonToXMLService(applicationJarPath, service.getName(),
								service.getVersion(), newOperation.getName(), jsonData.getSourceResponseFileName(),
								newEntity.getName(), newEntity.getVersion());
					}
					if (jsonData.getDestinationResponseFileName() != null) {
						destinationResponseFileLocation = copingFilesJsonToXMLService(applicationJarPath,
								service.getName(), service.getVersion(), newOperation.getName(),
								jsonData.getDestinationResponseFileName(), newEntity.getName(), newEntity.getVersion());
					}
				} catch (Exception e) {
					e.printStackTrace();
				}

			} else if (newEntity.getServiceType().equals(ServiceType.JSON2XML)) {
				try {
					JsonToXML jsonToXml = jsonToXMLRepository.findByServiceIDAndOperationID(service.getServiceID(),
							operation.getOperationId());

					jsonToXMLEntity.setId(UUID.randomUUID().toString());
					jsonToXMLEntity.setOperationID(generateOperationId);
					jsonToXMLEntity.setServiceID(newEntity.getServiceID());
					jsonToXMLEntity.setHttpMethod(jsonToXml.getHttpMethod());
					jsonToXMLEntity.setHttpHeader(jsonToXml.getHttpHeader());
					jsonToXMLEntity.setPathParams(jsonToXml.getPathParams());
					jsonToXMLEntity.setQueryParams(jsonToXml.getQueryParams());
					jsonToXMLEntity.setTokenHeaders(jsonToXml.getTokenHeaders());
					jsonToXMLEntity.setContentType(jsonToXml.getContentType());
					jsonToXMLEntity.setContentTypeRespponse(jsonToXml.getContentTypeRespponse());
					jsonToXMLEntity.setAuthenticationScheme(jsonToXml.getAuthenticationScheme());
					jsonToXMLEntity.setUserId(jsonToXml.getUserId());
					jsonToXMLEntity.setPassword(jsonToXml.getPassword());
					jsonToXMLEntity.setToken(jsonToXml.getToken());
					jsonToXMLEntity.setServiceUrl(jsonToXml.getServiceUrl());
					jsonToXMLEntity.setSourceRequestFileName(jsonToXml.getSourceRequestFileName());
					jsonToXMLEntity.setDestinationRequestFileName(jsonToXml.getDestinationRequestFileName());
					jsonToXMLEntity.setSourceResponseFileName(jsonToXml.getSourceResponseFileName());
					jsonToXMLEntity.setDestinationResponseFileName(jsonToXml.getDestinationResponseFileName());
					jsonToXMLEntity.setPrePostSetdata(jsonToXml.getPrePostSetdata());
					jsonToXMLEntity.setDrServiceUrl(jsonToXml.getDrServiceUrl());
					jsonToXMLEntity.setDrTokenURL(jsonToXml.getDrTokenURL());
					jsonToXMLEntity.setEnableDRURL(jsonToXml.getEnableDRURL());
					jsonToXMLEntity.setDbParams(jsonToXml.getDbParams());
					jsonToXMLEntity.setSourceRequestFileName(jsonToXml.getSourceRequestFileName());
					jsonToXMLEntity.setSourceResponseFileName(jsonToXml.getSourceResponseFileName());
					jsonToXMLEntity.setDestinationRequestFileName(jsonToXml.getDestinationRequestFileName());
					jsonToXMLEntity.setDestinationResponseFileName(jsonToXml.getDestinationResponseFileName());
					jsonToXMLRepository.save(jsonToXMLEntity);
					logger.info("saved JSON2XML");

					if (jsonToXml.getSourceRequestFileName() != null) {
						sourceRequestFileLocation = copingFilesJsonToXMLService(applicationJarPath, service.getName(),
								newEntity.getVersion(), newOperation.getName(), jsonToXml.getSourceRequestFileName(),
								newEntity.getName(), newEntity.getVersion());
					}
					if (jsonToXml.getDestinationRequestFileName() != null) {
						destinationRequestFileLocation = copingFilesJsonToXMLService(applicationJarPath,
								service.getName(), newEntity.getVersion(), newOperation.getName(),
								jsonToXml.getDestinationRequestFileName(), newEntity.getName(), newEntity.getVersion());
					}
					if (jsonToXml.getSourceResponseFileName() != null) {
						sourceResponseFileLocation = copingFilesJsonToXMLService(applicationJarPath, service.getName(),
								newEntity.getVersion(), newOperation.getName(), jsonToXml.getSourceResponseFileName(),
								newEntity.getName(), newEntity.getVersion());
					}
					if (jsonToXml.getDestinationResponseFileName() != null) {
						destinationResponseFileLocation = copingFilesJsonToXMLService(applicationJarPath,
								service.getName(), newEntity.getVersion(), newOperation.getName(),
								jsonToXml.getDestinationResponseFileName(), newEntity.getName(),
								newEntity.getVersion());
					}

				} catch (Exception e) {
					e.printStackTrace();
				}

			} else if (newEntity.getServiceType().equals(ServiceType.EMAIL)) {
				try {
					EmailAdapterEntity emailData = emailRepository.findByServiceIdAndOperationId(service.getServiceID(),
							operation.getOperationId());

					adapterEntity.setServiceId(newEntity.getServiceID());
					adapterEntity.setOperationId(generateOperationId);
					adapterEntity.setOperationMode(emailData.getOperationMode());
					adapterEntity.setNotificationType(emailData.getNotificationType());
					adapterEntity.setHostName(emailData.getHostName());
					adapterEntity.setProtocol(emailData.getProtocol());
					adapterEntity.setEmailUsername(emailData.getEmailUsername());
					adapterEntity.setEmailPassword(emailData.getEmailPassword());
					adapterEntity.setPort(emailData.getPort());
					adapterEntity.setSenderId(emailData.getSenderId());
					adapterEntity.setEmailSubject(emailData.getEmailSubject());
					adapterEntity.setEmailSmsBodyFilename(emailData.getEmailSmsBodyFilename());
					adapterEntity.setCreatedDate(new Date());
					adapterEntity.setCreatedBy(emailData.getCreatedBy());
					adapterEntity.setUpdatedDate(new Date());
					adapterEntity.setModifiedBy(emailData.getModifiedBy());
					adapterEntity.setName(emailData.getName());
					adapterEntity.setApiDescription(emailData.getApiDescription());
					adapterEntity.setApiName(emailData.getApiName());

					emailRepository.save(adapterEntity);
					logger.info("saved EMAIL");

					if (emailData.getEmailSmsBodyFilename() != null) {
						sourceRequestFileLocation = copingFilesEmailService(applicationJarPath, service.getName(),
								service.getVersion(), newOperation.getName(), emailData.getEmailSmsBodyFilename(),
								newEntity.getName(), newEntity.getVersion());
					}
				} catch (Exception e) {
					e.printStackTrace();
				}
			} else if (newEntity.getServiceType().equals(ServiceType.ORCHESTRATION)) {
				try {
					List<OrchestrationEntity> orchData = orchestrationRepository
							.findByServiceId(service.getServiceID());

					for (OrchestrationEntity orchestrationEntity : orchData) {
						OrchestrationEntity newOrch = new OrchestrationEntity();
						newOrch.setServiceId(newEntity.getServiceID());
						newOrch.setOrchServiceId(orchestrationEntity.getOrchServiceId());
						newOrch.setOrchOperationId(orchestrationEntity.getOrchOperationId());
						newOrch.setApiSequence(orchestrationEntity.getApiSequence());
						newOrch.setRetryCount(orchestrationEntity.getRetryCount());
						newOrch.setProcessLogicFilename(orchestrationEntity.getProcessLogicFilename());
						newOrch.setOperationMode(orchestrationEntity.getOperationMode());
						newOrch.setCreatedDate(orchestrationEntity.getCreatedDate());
						newOrch.setCreatedBy(orchestrationEntity.getCreatedBy());
						newOrch.setUpdatedDate(orchestrationEntity.getCreatedDate());
						newOrch.setModifiedBy(orchestrationEntity.getModifiedBy());
						newOrch.setName(orchestrationEntity.getName());
						newOrch.setApiDescription(orchestrationEntity.getApiDescription());
						newOrch.setApiName(orchestrationEntity.getApiName());
						newOrch.setServiceName(orchestrationEntity.getServiceName());
						newOrch.setOperationName(orchestrationEntity.getOperationName());
						orchEntity.add(newOrch);
					}
					orchestrationRepository.saveAll(orchEntity);
					logger.info("saved ORCHESTRATION");
				} catch (Exception e) {
					e.printStackTrace();
				}

			}else if (newEntity.getServiceType().equals(ServiceType.JSON2ISO)) {
				Json2JsonServiceDefinition isonData = new Json2JsonServiceDefinition();
				IsoMapping isoData= new IsoMapping();
				try {
					isoData = isoMappingRepository.findByServiceIdAndOperationId(service.getServiceID(), operation.getOperationId());
					IsoMapping updatedIsoMapping = new IsoMapping();

					updatedIsoMapping.setMappingID(UUID.randomUUID().toString());
					updatedIsoMapping.setServiceId(newEntity.getServiceID());
					updatedIsoMapping.setOperationId(generateOperationId);
					updatedIsoMapping.setIsoPortNo(isoData.getIsoPortNo());
					updatedIsoMapping.setIsoHostName(isoData.getIsoHostName());
					updatedIsoMapping.setIsoChannelName(isoData.getIsoChannelName());
					updatedIsoMapping.setIsoOperationType(isoData.getIsoOperationType());
					updatedIsoMapping.setCreatedBy(isoData.getCreatedBy());
					updatedIsoMapping.setUpdatedDate(isoData.getUpdatedDate());
					updatedIsoMapping.setModifiedBy(isoData.getModifiedBy());
					updatedIsoMapping.setSourceRequestFileData(isoData.getSourceRequestFileData());
					updatedIsoMapping.setDestinationRequestFileData(isoData.getDestinationRequestFileData());
					updatedIsoMapping.setSourceResponseFileData(isoData.getSourceResponseFileData());
					updatedIsoMapping.setDestinationResponseFileData(isoData.getDestinationResponseFileData());
					updatedIsoMapping.setReqMapping(isoData.getReqMapping());
					updatedIsoMapping.setResMapping(isoData.getResMapping());

					// Now you can save the updatedIsoMapping to the repository
					isoMappingRepository.save(updatedIsoMapping);

					logger.info("saved JSON2JSON");

					if (isonData.getSourceRequestFileName() != null) {
						sourceRequestFileLocation = copingFilesJsonToXMLService(applicationJarPath, service.getName(),
								service.getVersion(), newOperation.getName(), isonData.getSourceRequestFileName(),
								newEntity.getName(), newEntity.getVersion());
					}
					if (isonData.getDestinationRequestFileName() != null) {
						destinationRequestFileLocation = copingFilesJsonToXMLService(applicationJarPath,
								service.getName(), service.getVersion(), newOperation.getName(),
								isonData.getDestinationRequestFileName(), newEntity.getName(), newEntity.getVersion());
					}
					if (isonData.getSourceResponseFileName() != null) {
						sourceResponseFileLocation = copingFilesJsonToXMLService(applicationJarPath, service.getName(),
								service.getVersion(), newOperation.getName(), isonData.getSourceResponseFileName(),
								newEntity.getName(), newEntity.getVersion());
					}
					if (isonData.getDestinationResponseFileName() != null) {
						destinationResponseFileLocation = copingFilesJsonToXMLService(applicationJarPath,
								service.getName(), service.getVersion(), newOperation.getName(),
								isonData.getDestinationResponseFileName(), newEntity.getName(), newEntity.getVersion());
					}
				} catch (Exception e) {
					e.printStackTrace();
				}

			}
		}
		newEntity = repository.save(newEntity);

		return newEntity;
	}

	private String copingFilesEmailService(String applicationJarPath, String serviceName, Double version, String name2,
			String emailSmsBodyFilename, String serviceNameFromReq, Double versionFromReq) {

		String path = applicationJarPath + File.separator + serviceName + "_" + version;
		String pathNew = applicationJarPath + File.separator + serviceNameFromReq + "_" + versionFromReq;

		File source = new File(path);
		File dest = new File(pathNew);
		try {
			FileUtils.copyDirectory(source, dest);
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	private String copingFilesJsonToXMLService(String applicationJarPath, String serviceName, Double version,
			String name2, String sourceRequestFileName, String serviceNameNew, Double versionFromReq) {
		String path = applicationJarPath + File.separator + serviceName + "_" + version;
		String pathNew = applicationJarPath + File.separator + serviceNameNew + "_" + versionFromReq;

		File source = new File(path);
		File dest = new File(pathNew);
		try {
			FileUtils.copyDirectory(source, dest);
		} catch (IOException e) {
			e.printStackTrace();
		}

		return null;
	}

	private String copingFilesJsonToXML(String applicationJarPath, String name, Double version, String operationName,
			String sourceRequestFileName, String operationNameNew) {

		String path = applicationJarPath + File.separator + name + "_" + version + File.separator + operationName;
		String pathNew = applicationJarPath + File.separator + name + "_" + version + File.separator + operationNameNew;

		File source = new File(path);
		File dest = new File(pathNew);
		try {
			FileUtils.copyDirectory(source, dest);
		} catch (IOException e) {
			e.printStackTrace();
		}

		return null;
	}

	public Operation cloningOperation(CloningOperationRequest req) {
		Operation operation = operationRepository.getOne(req.getOperationId());
		ServiceDefinition definition = repository.getOne(operation.getServicedefinition_serviceid());
		Operation newOperation = new Operation();
		Json2JsonServiceDefinition newjsonEntity = new Json2JsonServiceDefinition();
		JsonToXML jsonToXMLEntity = new JsonToXML();
		EmailAdapterEntity adapterEntity = new EmailAdapterEntity();
		IsoMapping isoMappingEntity =new IsoMapping();
		
		List<OrchestrationEntity> orchEntity = new ArrayList<OrchestrationEntity>();

		String sourceRequestFileLocation = null, destinationRequestFileLocation = null,
				sourceResponseFileLocation = null, destinationResponseFileLocation = null;
		String applicationJarPath = env.getProperty("applicationJarFileLocation");

		if (operation.getOperationId() != null) {

			String generateOperationId = UUID.randomUUID().toString();
			newOperation.setOperationId(generateOperationId);
			newOperation.setServicedefinition_serviceid(operation.getServicedefinition_serviceid());
			newOperation.setApiName(req.getApiName());
			newOperation.setAppOperationName(req.getApiName());
			newOperation.setApiDescription(req.getApiDescription());
			newOperation.setName(req.getApiName());
			newOperation.setQuery(operation.getQuery());
			newOperation.setPrePostSetdata(operation.getPrePostSetdata());
			newOperation = operationRepository.save(newOperation);

			if (definition.getServiceType().equals(ServiceType.JSON2JSON)) {
				Json2JsonServiceDefinition jsonData = new Json2JsonServiceDefinition();
				try {
					Optional<Json2JsonServiceDefinition> json = json2JsonServiceDefinitionRepository
							.findByServiceIdAndOperationId(operation.getServicedefinition_serviceid(),
									operation.getOperationId());
					jsonData = json.get();
					newjsonEntity.setId(UUID.randomUUID().toString());
					newjsonEntity.setServiceId(operation.getServicedefinition_serviceid());
					newjsonEntity.setOperationId(generateOperationId);
					newjsonEntity.setName(req.getApiName());
					newjsonEntity.setDescription(jsonData.getDescription());
					newjsonEntity.setProviderCallbackUrl(jsonData.getProviderCallbackUrl());
					newjsonEntity.setTargerEnvironment(jsonData.getTargerEnvironment());
					newjsonEntity.setContentType(jsonData.getContentType());
					newjsonEntity.setRequestUrl(jsonData.getRequestUrl());
					newjsonEntity.setTokenUrl(jsonData.getTokenUrl());
					newjsonEntity.setHttpMethod(jsonData.getHttpMethod());
					newjsonEntity.setAuthorizationType(jsonData.getAuthorizationType());
					newjsonEntity.setStatus(jsonData.getStatus());
					newjsonEntity.setRequestBody(jsonData.getRequestBody());
					newjsonEntity.setQueryParams(jsonData.getQueryParams());
					newjsonEntity.setPathParams(jsonData.getPathParams());
					newjsonEntity.setTokenHeaders(jsonData.getTokenHeaders());
					newjsonEntity.setRequestHeaders(jsonData.getRequestHeaders());
					newjsonEntity.setFormUrlEncodedFields(jsonData.getFormUrlEncodedFields());
					newjsonEntity.setUserId(jsonData.getUserId());
					newjsonEntity.setPassword(jsonData.getPassword());
					newjsonEntity.setVersion(jsonData.getVersion());
					newjsonEntity.setApiName(jsonData.getApiName());
					newjsonEntity.setApiDescription(jsonData.getApiDescription());
					newjsonEntity.setSourceRequestFileName(jsonData.getSourceRequestFileName());
					newjsonEntity.setDestinationRequestFileName(jsonData.getDestinationRequestFileName());
					newjsonEntity.setSourceResponseFileName(jsonData.getSourceResponseFileName());
					newjsonEntity.setDestinationResponseFileName(jsonData.getDestinationResponseFileName());
					newjsonEntity.setOperationMode(jsonData.getOperationMode());
					newjsonEntity.setPrePostSetdata(jsonData.getPrePostSetdata());
					newjsonEntity.setDrServiceUrl(jsonData.getDrServiceUrl());
					newjsonEntity.setDrTokenURL(jsonData.getDrTokenURL());
					newjsonEntity.setEnableDRURL(jsonData.getEnableDRURL());
					newjsonEntity.setDbParams(jsonData.getDbParams());
					newjsonEntity.setCreatedDate(new Date());
					newjsonEntity.setCreatedBy(jsonData.getCreatedBy());
					newjsonEntity.setUpdatedDate(new Date());
					newjsonEntity.setModifiedBy(jsonData.getModifiedBy());
					json2JsonServiceDefinitionRepository.save(newjsonEntity);
					logger.info("saved JSON2JSON");

					String operationNameNew = newOperation.getApiName();

					if (jsonData.getSourceRequestFileName() != null) {
						sourceRequestFileLocation = copingFilesJsonToXML(applicationJarPath,
								definition.getApplicationServiceName(), definition.getVersion(), operation.getName(),
								jsonData.getSourceRequestFileName(), operationNameNew);
					}
					if (jsonData.getDestinationRequestFileName() != null) {
						destinationRequestFileLocation = copingFilesJsonToXML(applicationJarPath,
								definition.getApplicationServiceName(), definition.getVersion(), operation.getName(),
								jsonData.getDestinationRequestFileName(), operationNameNew);
					}
					if (jsonData.getSourceResponseFileName() != null) {
						sourceResponseFileLocation = copingFilesJsonToXML(applicationJarPath,
								definition.getApplicationServiceName(), definition.getVersion(), newOperation.getName(),
								jsonData.getSourceResponseFileName(), operationNameNew);
					}
					if (jsonData.getDestinationResponseFileName() != null) {
						destinationResponseFileLocation = copingFilesJsonToXML(applicationJarPath,
								definition.getApplicationServiceName(), definition.getVersion(), newOperation.getName(),
								jsonData.getDestinationResponseFileName(), operationNameNew);
					}
				} catch (Exception e) {
					e.printStackTrace();
				}

			} else if (definition.getServiceType().equals(ServiceType.JSON2XML)) {
				try {
					JsonToXML jsonToXml = jsonToXMLRepository.findByServiceIDAndOperationID(
							operation.getServicedefinition_serviceid(), operation.getOperationId());

					jsonToXMLEntity.setId(UUID.randomUUID().toString());
					jsonToXMLEntity.setOperationID(generateOperationId);
					jsonToXMLEntity.setServiceID(operation.getServicedefinition_serviceid());
					jsonToXMLEntity.setHttpMethod(jsonToXml.getHttpMethod());
					jsonToXMLEntity.setHttpHeader(jsonToXml.getHttpHeader());
					jsonToXMLEntity.setPathParams(jsonToXml.getPathParams());
					jsonToXMLEntity.setQueryParams(jsonToXml.getQueryParams());
					jsonToXMLEntity.setTokenHeaders(jsonToXml.getTokenHeaders());
					jsonToXMLEntity.setContentType(jsonToXml.getContentType());
					jsonToXMLEntity.setContentTypeRespponse(jsonToXml.getContentTypeRespponse());
					jsonToXMLEntity.setAuthenticationScheme(jsonToXml.getAuthenticationScheme());
					jsonToXMLEntity.setUserId(jsonToXml.getUserId());
					jsonToXMLEntity.setPassword(jsonToXml.getPassword());
					jsonToXMLEntity.setToken(jsonToXml.getToken());
					jsonToXMLEntity.setServiceUrl(jsonToXml.getServiceUrl());
					jsonToXMLEntity.setSourceRequestFileName(jsonToXml.getSourceRequestFileName());
					jsonToXMLEntity.setDestinationRequestFileName(jsonToXml.getDestinationRequestFileName());
					jsonToXMLEntity.setSourceResponseFileName(jsonToXml.getSourceResponseFileName());
					jsonToXMLEntity.setDestinationResponseFileName(jsonToXml.getDestinationResponseFileName());
					jsonToXMLEntity.setPrePostSetdata(jsonToXml.getPrePostSetdata());
					jsonToXMLEntity.setDrServiceUrl(jsonToXml.getDrServiceUrl());
					jsonToXMLEntity.setDrTokenURL(jsonToXml.getDrTokenURL());
					jsonToXMLEntity.setEnableDRURL(jsonToXml.getEnableDRURL());
					jsonToXMLEntity.setDbParams(jsonToXml.getDbParams());

					jsonToXMLRepository.save(jsonToXMLEntity);
					logger.info("saved JSON2XML");

					String operationNameNew = newOperation.getApiName();

					if (jsonToXml.getSourceRequestFileName() != null) {
						sourceRequestFileLocation = copingFilesJsonToXML(applicationJarPath,
								definition.getApplicationServiceName(), definition.getVersion(), operation.getName(),
								jsonToXml.getSourceRequestFileName(), operationNameNew);
					}
					if (jsonToXml.getDestinationRequestFileName() != null) {
						destinationRequestFileLocation = copingFilesJsonToXML(applicationJarPath,
								definition.getApplicationServiceName(), definition.getVersion(), operation.getName(),
								jsonToXml.getDestinationRequestFileName(), operationNameNew);
					}
					if (jsonToXml.getSourceResponseFileName() != null) {
						sourceResponseFileLocation = copingFilesJsonToXML(applicationJarPath,
								definition.getApplicationServiceName(), definition.getVersion(), newOperation.getName(),
								jsonToXml.getSourceResponseFileName(), operationNameNew);
					}
					if (jsonToXml.getDestinationResponseFileName() != null) {
						destinationResponseFileLocation = copingFilesJsonToXML(applicationJarPath,
								definition.getApplicationServiceName(), definition.getVersion(), newOperation.getName(),
								jsonToXml.getDestinationResponseFileName(), operationNameNew);
					}
				} catch (Exception e) {
					e.printStackTrace();
				}

			} else if (definition.getServiceType().equals(ServiceType.EMAIL)) {
				try {
					EmailAdapterEntity emailData = emailRepository.findByServiceIdAndOperationId(
							operation.getServicedefinition_serviceid(), operation.getOperationId());

					adapterEntity.setServiceId(operation.getServicedefinition_serviceid());
					adapterEntity.setOperationId(generateOperationId);
					adapterEntity.setOperationMode(emailData.getOperationMode());
					adapterEntity.setNotificationType(emailData.getNotificationType());
					adapterEntity.setHostName(emailData.getHostName());
					adapterEntity.setProtocol(emailData.getProtocol());
					adapterEntity.setEmailUsername(emailData.getEmailUsername());
					adapterEntity.setEmailPassword(emailData.getEmailPassword());
					adapterEntity.setPort(emailData.getPort());
					adapterEntity.setSenderId(emailData.getSenderId());
					adapterEntity.setEmailSubject(emailData.getEmailSubject());
					adapterEntity.setEmailSmsBodyFilename(emailData.getEmailSmsBodyFilename());
					adapterEntity.setCreatedDate(new Date());
					adapterEntity.setCreatedBy(emailData.getCreatedBy());
					adapterEntity.setUpdatedDate(new Date());
					adapterEntity.setModifiedBy(emailData.getModifiedBy());
					adapterEntity.setName(emailData.getName());
					adapterEntity.setApiDescription(emailData.getApiDescription());
					adapterEntity.setApiName(emailData.getApiName());
					emailRepository.save(adapterEntity);
					logger.info("saved EMAIL");

					if (emailData.getEmailSmsBodyFilename() != null) {
						sourceRequestFileLocation = copingFilesEmailOperation(applicationJarPath, definition.getName(),
								definition.getVersion(), operation.getName(), newOperation.getName());
					}

				} catch (Exception e) {
					e.printStackTrace();
				}
			} else if (definition.getServiceType().equals(ServiceType.ORCHESTRATION)) {

				try {
					List<OrchestrationEntity> orchData = orchestrationRepository
							.findByServiceId(operation.getServicedefinition_serviceid());

					for (OrchestrationEntity orchestrationEntity : orchData) {
						OrchestrationEntity newOrch = new OrchestrationEntity();
						newOrch.setServiceId(operation.getServicedefinition_serviceid());
						newOrch.setOperationId(newOperation.getOperationId());
						newOrch.setOrchServiceId(orchestrationEntity.getOrchServiceId());
						newOrch.setOrchOperationId(orchestrationEntity.getOrchOperationId());
						newOrch.setApiSequence(orchestrationEntity.getApiSequence());
						newOrch.setRetryCount(orchestrationEntity.getRetryCount());
						newOrch.setProcessLogicFilename(orchestrationEntity.getProcessLogicFilename());
						newOrch.setOperationMode(orchestrationEntity.getOperationMode());
						newOrch.setCreatedDate(orchestrationEntity.getCreatedDate());
						newOrch.setCreatedBy(orchestrationEntity.getCreatedBy());
						newOrch.setUpdatedDate(orchestrationEntity.getCreatedDate());
						newOrch.setModifiedBy(orchestrationEntity.getModifiedBy());
						newOrch.setName(orchestrationEntity.getName());
						newOrch.setApiDescription(orchestrationEntity.getApiDescription());
						newOrch.setApiName(orchestrationEntity.getApiName());
						newOrch.setServiceName(orchestrationEntity.getServiceName());
						newOrch.setOperationName(orchestrationEntity.getOperationName());
						orchEntity.add(newOrch);
					}
					orchestrationRepository.saveAll(orchEntity);
					logger.info("saved ORCHESTRATION");
				} catch (Exception e) {
					e.printStackTrace();
				}

			} else if (definition.getServiceType().equals(ServiceType.JSON2ISO)) {
				IsoMapping isoData = isoMappingRepository.findByServiceIdAndOperationId(
						operation.getServicedefinition_serviceid(), operation.getOperationId());
				
				isoMappingEntity.setMappingID(UUID.randomUUID().toString());
				isoMappingEntity.setServiceId(operation.getServicedefinition_serviceid());
				isoMappingEntity.setOperationId(newOperation.getOperationId());
				isoMappingEntity.setIsoPortNo(isoData.getIsoPortNo());
				isoMappingEntity.setIsoHostName(isoData.getIsoHostName());
				isoMappingEntity.setIsoChannelName(isoData.getIsoChannelName());
				isoMappingEntity.setIsoOperationType(isoData.getIsoOperationType());
				isoMappingEntity.setCreatedBy(isoData.getCreatedBy());
				isoMappingEntity.setUpdatedDate(isoData.getUpdatedDate());
				isoMappingEntity.setModifiedBy(isoData.getModifiedBy());
				isoMappingEntity.setSourceRequestFileData(isoData.getSourceRequestFileData());
				isoMappingEntity.setDestinationRequestFileData(isoData.getDestinationRequestFileData());
				isoMappingEntity.setSourceResponseFileData(isoData.getSourceResponseFileData());
				isoMappingEntity.setDestinationResponseFileData(isoData.getDestinationResponseFileData());
				isoMappingEntity.setReqMapping(isoData.getReqMapping());
				isoMappingEntity.setResMapping(isoData.getResMapping());
				
				isoMappingRepository.save(isoMappingEntity);

			} else {
				logger.info("operation not found");
			}

		}
		return newOperation;
	}

	private String copingFilesEmailOperation(String applicationJarPath, String name, Double version,
			String operationName, String operationNameNew) {
		String path = applicationJarPath + File.separator + name + "_" + version + File.separator + operationName;
		String pathNew = applicationJarPath + File.separator + name + "_" + version + File.separator + operationNameNew;

		File source = new File(path);
		File dest = new File(pathNew);
		try {
			FileUtils.copyDirectory(source, dest);
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	public void createHistory(String serviceType, ServiceDefinition serviceDefinition, String operationId, JsonToXML jsonToXML, Json2JsonServiceDefinition jsontojson
			,EmailAdapterEntity emailAdapterEntity,OrchestrationEntity orchestrationEntity, DatabaseDetails databaseDetailsEntity) {

		if(!serviceType.equalsIgnoreCase("ORCHESTRATION")) {
			logger.info("serviceDefinition.getOperations().size() == "+serviceDefinition.getOperations().size());
			if (serviceDefinition.getOperations() != null && serviceDefinition.getOperations().size() > 0) {
				Set<Operation> opr = serviceDefinition.getOperations();
				for (Operation ope : opr) {
					if (operationId.equals( ope.getOperationId())) {
						
						Optional<Operation> operation	= operationRepository.findById(operationId);

						ModelMapper mapper = new ModelMapper();
						OperationHistory operationHis = mapper.map(operation.get(), OperationHistory.class);
						operationHistoryRepository.save(operationHis);

						if(serviceType.equals("JSON2XML")) {

							ModelMapper jsontoxmlMap = new ModelMapper();
							JsonToXMLHistory jsonToXmlHis = jsontoxmlMap.map(jsonToXML, JsonToXMLHistory.class);
							jsonToXMLHistoryRepository.save(jsonToXmlHis);

						}

						if(serviceType.equals("JSONTOJSON")) {

							ModelMapper jsontoJsonMap = new ModelMapper();
							Json2JsonServiceDefinitionHistory jsonToXmlHis = jsontoJsonMap.map(jsontojson, Json2JsonServiceDefinitionHistory.class);
							json2JsonServiceDefinitionHistoryRepository.save(jsonToXmlHis);

						}

						if(serviceType.equals("EMAIL")) {
							ModelMapper emailMap = new ModelMapper();
							EmailAdapterHistoryEntity emailAdapterHisEntity = emailMap.map(emailAdapterEntity, EmailAdapterHistoryEntity.class);
							emailAdapterHistoryEntityRepository.save(emailAdapterHisEntity);
						}

						if(serviceType.equals("JSON2DB")) {
							ModelMapper databaseMap = new ModelMapper();
							DatabaseDetailsHistory databaseMapHisEntity = databaseMap.map(databaseDetailsEntity, DatabaseDetailsHistory.class);
							databaseDetailHistoryRepository.save(databaseMapHisEntity);
						}

					}

				}
			}
		}else {

			if(serviceType.equals("ORCHESTRATION")) {

				ModelMapper orchesMap = new ModelMapper();
				OrchestrationHistoryEntity orchestrationHisEntity = orchesMap.map(orchestrationEntity, OrchestrationHistoryEntity.class);
				orchestrationHistoryRepository.save(orchestrationHisEntity);

			}

		}
	}
	
	public void createServiceHistory(ServiceDefinition serviceDefinition) {
		ModelMapper serviceMapper = new ModelMapper();
		ServiceDefinitionHistory serviceDefHis = serviceMapper.map(serviceDefinition, ServiceDefinitionHistory.class);
		try {
			serviceDefinitionHisRepository.save(serviceDefHis);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	
	public void createDbHistory(DatabaseDetails databaseDetails) {
		ModelMapper dbDetailsMapper = new ModelMapper();
		DatabaseDetailsHistory dbDetailsHis = dbDetailsMapper.map(databaseDetails, DatabaseDetailsHistory.class);
		databaseDetailHistoryRepository.save(dbDetailsHis); 
	}

	public String getInputFormatType(MultipartFile sourceRequestFile) {
		String sourceRequest = "";
		String inputFormatType = "";
		try {
			if (sourceRequestFile != null) {
				sourceRequest = (new String(sourceRequestFile.getBytes(), StandardCharsets.UTF_8));
				inputFormatType = commonUtil.isXMLInputXMLAdapter(sourceRequest);
				logger.info("inputFormatType == " + inputFormatType);
			}
		} catch (IOException e) {
			inputFormatType = "JSONTOXML";
			e.printStackTrace();
		}
		return inputFormatType;
	}
	
	public String getRequestJson (String adapterType, String operationId) {
		String requestJson = "{}";
		try {
			List<Object[]> results = null;
			
			if ("JSONAdapter".equals(adapterType)) {
				results = operationRepository.retrieveJsonDetails(operationId);
			} else if ("ISOAdapter".equals(adapterType)) {
				results = operationRepository.retrieveJsonISODetails(operationId);
			} else if ("Orchestration".equals(adapterType)) {
				results = operationRepository.retrieveJsonDetails(operationId);
			} else if ("XMLAdapter".equals(adapterType)) {
				results = operationRepository.retrieveXMLDetails(operationId);
			} else if ("DBAdapter".equals(adapterType)) {
				results = operationRepository.retrieveDBDetails(operationId);
			}
			if (results != null && results.size() > 0) {
				Object[] result = results.get(0);
				if ("JSONAdapter".equals(adapterType)) {
					requestJson =  "{}" ;
				} else if ("ISOAdapter".equals(adapterType)) {
					requestJson =  (result[4] != null ? (String) result[4] : null);
				} else if ("Orchestration".equals(adapterType)) {
					requestJson =  "{}" ;
				} else if ("XMLAdapter".equals(adapterType)) {
					requestJson =  (result[4] != null ? (String) result[4] : null) ;
				} else if ("DBAdapter".equals(adapterType)) {
					requestJson = "{\r\n" + "    \"fieldName1\": \"fieldValue1\",\r\n"
							+ "    \"fieldName2\": \"fieldValue2\",\r\n" + "    \"fieldName3\": \"fieldValue3\",\r\n"
							+ "    \"channelType\": \"MOBILEAPP\",\r\n" + "    \"auditRefNo\": \"111111111111\",\r\n"
							+ "    \"userName\": \"Naresh\"\r\n" + "}" ;
				}
			}
		} catch (Exception e) {
			requestJson = "{}";
			logger.error("Failed to create Swagger Json for adapter type = {}, Reason - {}", adapterType);
		}
		return requestJson;
	}

	public Map<String, ClassMetadata> createSwiftAdapter(SwiftAdapterRequest req) {
		HashMap<String, ClassMetadata> returnData = new HashMap<String, ClassMetadata>();

		ServiceDefinition service = repository.findById(req.getServiceId()).get();
		SwiftTransferDefinition entity = new SwiftTransferDefinition();
		if (service.getOperations() == null || service.getOperations().size() == 0) {
			service.setOperations(new HashSet<Operation>());
		}

		Operation j2jOperation = null;
		String operationName = req.getAppOperationName();
		Optional<Operation> opr = service.getOperations().stream().filter(
				op -> op.getAppOperationName() != null && operationName.equalsIgnoreCase(op.getAppOperationName()))
				.findFirst();
		if (opr.isPresent()) {
			j2jOperation = opr.get();
		} else {
			j2jOperation = new Operation();
			j2jOperation.setOperationId(UUID.randomUUID().toString());
			
			j2jOperation.setApiName(req.getApiName());
			j2jOperation.setApiDescription(req.getApiDescription());
			j2jOperation.setAppOperationName(req.getAppOperationName() );
			j2jOperation.setName(req.getAppOperationName());
			service.getOperations().add(j2jOperation);
		}

		cacheClearTask.removeServiceDefinition(service.getName(), j2jOperation.getName(), service.getVersion(),
				ServiceType.SWIFT.getType());
		Optional<SwiftTransferDefinition> existingSwift = swiftAdapterRepository
				.findByServiceIdAndOperationId(service.getServiceID(), j2jOperation.getOperationId());

		if (existingSwift.isPresent()) {
			entity.setServiceId(existingSwift.get().getServiceId());
			entity.setOperationId(existingSwift.get().getOperationId());
			entity.setId(existingSwift.get().getId());
		} else {

			Integer lastId = null;
			try {
				Integer maxId = swiftAdapterRepository.getNextId();
				lastId = (maxId == null ? 1 : (maxId + 1));
			} catch (Exception ex) {
				logger.error("Unable to fetch user getNextId :", ex);
				List<String> errors = new ArrayList<>();
				errors.add(ex.getMessage());
				new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"Unable to generate the id.\"}",
						HttpStatus.BAD_REQUEST);
			}
			entity.setId(lastId);
			entity.setServiceId(req.getServiceId());
			entity.setOperationId(j2jOperation.getOperationId());
		}
			
		entity.setCronExpression("0 0/59 * * * *");//req.getCronExpression());
		entity.setSourcePath(req.getSourcePath());
		entity.setSourceBackupPath(req.getSourceBackupPath());
		entity.setSourceType(SwiftType.fromValue(req.getSourceType()));
		entity.setSourcePattern(req.getSourcePattern());
		entity.setDestinationPath(req.getDestinationPath());
		entity.setDestinationType(SwiftType.fromValue(req.getDestinationType()));
		entity.setDestinationPattern(req.getDestinationPattern());
		entity.setErrorFilesPath(req.getErrorFilesPath());
		entity.setCreatedBy(req.getCreatedBy() );
		entity.setCreatedDate(new Date());
		entity.setEnabled( true );
		service.getOperations().add(j2jOperation);
		repository.save(service);
		swiftAdapterRepository.save(entity);
		ClassMetadata cm = new ClassMetadata();
		cm.getAdditionalProperties().put("operationId", entity.getOperationId());
		cm.getAdditionalProperties().put("serviceId", entity.getServiceId() );
		cm.getAdditionalProperties().put("serviceType", ServiceType.SWIFT.toString());
		returnData.put("operationInfo", cm);

		cm.getAdditionalProperties().put("id", entity.getId());
		return returnData;
	}

}

