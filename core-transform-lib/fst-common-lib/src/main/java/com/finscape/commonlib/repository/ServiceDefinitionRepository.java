package com.finscape.commonlib.repository;

import java.util.List;
import java.util.Set;

import jakarta.transaction.Transactional;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.ServiceDefinition;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.model.StatusType;

@Repository
public interface ServiceDefinitionRepository extends JpaRepository<ServiceDefinition, String> {
	
	public List<ServiceDefinition> findByNameContainsAllIgnoreCaseAndStatusInOrderByCreatedDateDesc(String name,
			@Nullable Set<StatusType> states);

	public List<ServiceDefinition> findByServiceTypeAndStatusInOrderByCreatedDateDesc(ServiceType serviceType,
			@Nullable Set<StatusType> states);

	public List<ServiceDefinition> findByNameContainsAllIgnoreCaseAndServiceTypeAndStatusInOrderByCreatedDateDesc(String name,
			ServiceType serviceType, @Nullable Set<StatusType> states);

	public List<ServiceDefinition> findAllByStatusInOrderByCreatedDateDesc(@Nullable Set<StatusType> states);

	public static final String GET_SERVICES = "select id,name,version,\"type\",category,\"module\",status from servicedefinition where status in (0,1) order by created_date desc";

	@Query(value = GET_SERVICES, nativeQuery = true)
	public List<Object[]> getAllServices();
	
	public static final String GET_SERVICES_DETAILS = "SELECT sd.id, sd.name, sd.version, sd.serviceType, "
			+ " sd.category, sd.module, sd.status, op.operationId, op.apiName, op.appOperationName, op.apiDescription, "
			+ " op.name, op.soapAction, op.servicedefinition_serviceid, op.requestClass, op.responseClass, "
			+ " (CASE WHEN sd.serviceType = com.finscape.commonlib.model.ServiceType.JSON2JSON then (select requestUrl from Json2JsonServiceDefinition where operationId = op.operationId)  "
			+ " WHEN sd.serviceType = com.finscape.commonlib.model.ServiceType.JSON2XML then (select serviceUrl from JsonToXML where operationID = op.operationId) else '' end) "
            + " FROM ServiceDefinition sd "
            + " LEFT JOIN Operation op ON sd.id = op.servicedefinition_serviceid and op.appOperationName is not null "
            + " WHERE sd.status in (com.finscape.commonlib.model.StatusType.ACTIVE, com.finscape.commonlib.model.StatusType.INACTIVE) order by sd.createdDate desc " ;
	@Query(value = GET_SERVICES_DETAILS)
	public List<Object[]> getAllServicesDetails( );
	
	@Query(value = GET_SERVICES_DETAILS)
	public List<Object[]> getAllServicesDetails( Pageable pageable);
	
	
	/* Below Methods are using for JSONTOXML */
	
    @Query(value = "select sdf from ServiceDefinition sdf where sdf.name = :serviceName")
    ServiceDefinition findServiceDefinitionByName(@Param("serviceName") String serviceName);
    
    @Query(value = "select sdf from ServiceDefinition sdf where sdf.status = com.finscape.commonlib.model.StatusType.ACTIVE and sdf.name = :serviceName and sdf.version = :version ")
    ServiceDefinition findServiceDefinitionByNameAndVersion(@Param("serviceName") String serviceName, @Param("version") Double version);

    public static final String GET_XMLSERVICE_DETAILS = "SELECT sd.id, sd.backendSystem, op.id, jx.prePostSetdata, jx.httpHeader, jx.httpMethod, "
            + " jx.destinationRequestFileName, jx.sourceResponseFileName, jx.authenticationScheme, jx.userId, jx.password, "
            + " jx.contentType, jx.serviceUrl, jx.drServiceUrl, jx.drTokenURL, jx.enableDRURL, jx.pathParams, jx.queryParams, "
            + " jx.userId, jx.password, jx.authenticationScheme, sd.drStatus, op.manualMapping, "
            + " jx.sourceRequestFileData, jx.sourceResponseFileData, jx.destinationRequestFileData, "  
            + " jx.destinationResponseFileData, jx.reqMapping, jx.resMapping, op.inputFormatType, jx.dbParams "
            + " FROM ServiceDefinition sd "
            + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
            + " INNER JOIN JsonToXML jx ON jx.serviceID = sd.id AND jx.operationID = op.id "
            + " WHERE sd.name = :serviceName AND op.appOperationName = :operationName AND sd.version = :version " ;
    
    @Cacheable( value = "XMLAdapterServiceDetails",
            key=" #root.methodName + #serviceName + #operationName + #version", 
            unless = "#serviceName==null or #serviceName.length()==0 or #operationName==null or #operationName.length()==0 or #version==null" )
	@Query(value = GET_XMLSERVICE_DETAILS)
	public List<Object[]> retrieveXMLAdapterServiceDetails(@Param("serviceName") String serviceName, @Param("operationName") String operationName, @Param("version") double version);
	/* End */

	
	/* Below Methods are using for JSONTOJSON */

	public static final String GET_JSONSERVICE_DETAILS = "SELECT sd.id, op.id, sd.backendSystem, jx.httpMethod, "
            + " jx.destinationRequestFileName, jx.sourceResponseFileName, jx.password, jx.requestUrl, jx.tokenHeaders, "
            + " jx.requestHeaders, jx.authorizationType, jx.userName, jx.tokenUrl, jx.name, jx.pathParams, jx.queryParams, jx.oauthToken,"
            + " jx.id, jx.prePostSetdata, jx.formUrlEncodedFields, jx.drServiceUrl, jx.drTokenURL, jx.enableDRURL, jx.contentType, jx.dbParams, "
            + " sd.drStatus, op.manualMapping, "
            + " jx.sourceRequestFileData, jx.sourceResponseFileData, jx.destinationRequestFileData, "
            + " jx.destinationResponseFileData, jx.reqMapping, jx.resMapping, op.inputFormatType, jx.contentTypeResp"
            + " FROM ServiceDefinition sd "
            + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
            + " INNER JOIN Json2JsonServiceDefinition jx ON jx.serviceId = sd.id AND jx.operationId = op.id "
            + " WHERE sd.name = :serviceName AND op.appOperationName = :operationName AND sd.version = :version " ;

	@Cacheable(value = "JSONAdapterServiceDetails", key = " #root.methodName + #serviceName + #operationName + #version", unless = "#serviceName==null or #serviceName.length()==0 or #operationName==null or #operationName.length()==0 or #version==null")
	@Query(value = GET_JSONSERVICE_DETAILS)
	public List<Object[]> retrieveJSONAdapterServiceDetails(@Param("serviceName") String serviceName,
			@Param("operationName") String operationName, @Param("version") double version);
	
	@Transactional
	@Modifying
	@Query("update Json2JsonServiceDefinition js set js.oauthToken = :oauthToken where js.id = :id")
	void updateTokenById(@Param(value = "id") String id, @Param(value = "oauthToken") String oauthToken);
	
	public static final String GET_ORCHESTRATION_DETAILS = "SELECT orch.serviceId, orch.operationId, orch.orchServiceId, orch.orchOperationId, "
            + " orch.apiSequence, orch.retryCount, orch.processLogicFilename, "
            + " (SELECT sd_1.serviceType from ServiceDefinition sd_1 where sd_1.id=orch.orchServiceId) as serviceType, "
            + " (SELECT sd1.name from ServiceDefinition sd1 where sd1.id=orch.orchServiceId) as name, "
            + " (SELECT op1.appOperationName from Operation op1 where op1.operationId=orch.orchOperationId) as appOperationName , "
            + " (SELECT sd2.version from ServiceDefinition sd2 where sd2.id=orch.orchServiceId) as version, orch.prePostSetlogic "
            + " FROM ServiceDefinition sd "
            + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
            + " INNER JOIN OrchestrationEntity orch ON orch.serviceId = sd.id AND orch.operationId = op.id "
            + " WHERE sd.name = :serviceName AND op.appOperationName = :operationName AND sd.version = :version order by orch.apiSequence asc " ;

	@Cacheable(value = "OrchestrationServiceDetails", key = " #root.methodName + #serviceName + #operationName + #version", unless = "#serviceName==null or #serviceName.length()==0 or #operationName==null or #operationName.length()==0 or #version==null")
	@Query(value = GET_ORCHESTRATION_DETAILS)
	public List<Object[]> retrieveOrchestrationServiceDetails(@Param("serviceName") String serviceName, @Param("operationName") String operationName, @Param("version") double version);

	public static final String GET_ISO_SERVICE_DETAILS = "SELECT sd.id, op.id, sd.backendSystem, op.manualMapping, "
            + " op.sourceRequestFileName, op.destinationRequestFileName, op.sourceResponseFileName, op.destinationResponseFileName, "
            + " iso.sourceRequestFileData, iso.sourceResponseFileData, iso.destinationRequestFileData, iso.destinationResponseFileData, "
            + " iso.reqMapping, iso.resMapping, iso.isoPortNo, iso.isoHostName, iso.isoChannelName, iso.isoOperationType "
            + " FROM ServiceDefinition sd "
            + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
            + " INNER JOIN IsoMapping iso ON iso.serviceId = sd.id AND iso.operationId = op.id "
            + " WHERE sd.name = :serviceName AND op.appOperationName = :operationName AND sd.version = :version " ;

	@Cacheable(value = "ISOAdapterServiceDetails", key = " #root.methodName + #serviceName + #operationName + #version", unless = "#serviceName==null or #serviceName.length()==0 or #operationName==null or #operationName.length()==0 or #version==null")
	@Query(value = GET_ISO_SERVICE_DETAILS)
	public List<Object[]> retrieveISOAdapterServiceDetails(@Param("serviceName") String serviceName,
			@Param("operationName") String operationName, @Param("version") double version);
	
	public static final String GET_DBSERVICE_DETAILS = "SELECT sd.id, sd.status, sd.serviceType, op.id, da.databaseUrl, da.databaseUserName, "
			+ " da.dbPassword, da.databaseDriverName, da.databaseType, op.query, op.prePostSetdata, op.sourceRequestFileName, "
			+ " op.destinationRequestFileName, op.sourceResponseFileName, op.destinationResponseFileName "
			+ " FROM ServiceDefinition sd " + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " INNER JOIN DatabaseDetails da ON da.serviceId = sd.id"
			+ " WHERE sd.name = :serviceName AND op.appOperationName = :operationName AND sd.version = :version ";

	@Query(value = GET_DBSERVICE_DETAILS)
	public List<Object[]> retrieveDBAdapterServiceDetails(@Param("serviceName") String serviceName, @Param("operationName") String operationName, @Param("version") double version);

	/*
    public static final String GET_SERVICE_DETAILS_V1 = "SELECT new com.finscape.commonlib.apimanager.dto.ServiceDefinitionDTO("
    		+ " sd.id, op.id, sd.backendSystem, jx.httpHeader, jx.httpMethod, "
			+ " jx.sourceRequestFileName, jx.sourceRequestFileData, jx.sourceResponseFileName, jx.sourceResponseFileData,"
			+ " jx.destinationRequestFileName, jx.destinationRequestFileData, jx.destinationResponseFileName, jx.destinationResponseFileData, "
			+ " jx.reqMapping, jx.resMapping, "
			+ " jx.authenticationScheme, jx.userId, jx.password, "
		    + " jx.contentType, jx.serviceUrl, jx.drServiceUrl, jx.drTokenURL, jx.enableDRURL, jx.pathParams, jx.queryParams, "
		    + " sd.drStatus, op.manualMapping)"
//			+ " jx.password, jx.requestUrl, jx.tokenHeaders,"
//			+ " jx.requestHeaders, jx.authorizationType, jx.userName, jx.tokenUrl, jx.name, jx.pathParams, jx.queryParams, jx.oauthToken,"
//			+ " jx.id, jx.prePostSetdata, jx.formUrlEncodedFields, jx.drServiceUrl, jx.drTokenURL, jx.enableDRURL, jx.contentType, jx.dbParams, op.manualMapping) "
			+ " FROM ServiceDefinition sd "
			+ " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " INNER JOIN JsonToXML jx ON jx.serviceID = sd.id AND jx.operationID = op.id "
			+ " WHERE sd.name = :serviceName AND op.appOperationName = :operationName AND sd.version = :version " ;
    
	@Cacheable( value = "Json2XMLServiceDetailsV1",
			key=" #root.methodName + #serviceName + #operationName + #version", 
			unless = "#serviceName==null or #serviceName.length()==0 or #operationName==null or #operationName.length()==0 or #version==null" )
	@Query(value = GET_SERVICE_DETAILS_V1)
	public List<ServiceDefinitionDTO> retrieveServiceDetailsV1(@Param("serviceName") String serviceName, @Param("operationName") String operationName, @Param("version") double version);
	
	*/
	

	
	
	
	
}
