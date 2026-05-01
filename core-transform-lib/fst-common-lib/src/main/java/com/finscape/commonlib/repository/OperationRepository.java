package com.finscape.commonlib.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.Operation;

@Transactional
@Repository
public interface OperationRepository extends JpaRepository<Operation, String> {

	public static final String GET_OPERATIONS = "SELECT id, api_name, app_operation_name,api_description,"
			+ "name,soap_action,servicedefinition_serviceid," + "request_class,"
			+ "response_class FROM operation where app_operation_name is not null";

	@Query(value = "select operation from Operation operation where operation.name = :operationName")
	Optional<Operation> findByName(@Param("operationName") String operationName);

	@Query(value = "select operation from Operation operation where operation.name = ?1 and operation.servicedefinition_serviceid = ?2")
	Optional<Operation> findByNameAndServiceDefinitionId(String operationName, String serviceDefinitionId);

	@Query(value = GET_OPERATIONS, nativeQuery = true)
	public List<Object[]> getAllOperations();

	public static final String GET_OPERATION_BY_SERVICE = "SELECT id, api_name, app_operation_name,api_description,"
			+ "name,soap_action,servicedefinition_serviceid," + "request_class,"
			+ "response_class FROM operation where app_operation_name is not null and servicedefinition_serviceid = ?1";

	@Query(value = GET_OPERATION_BY_SERVICE, nativeQuery = true)
	public List<Object[]> getOpertionByServiceId(String serviceId);

	public static final String GET_JSON_DETAILS = "SELECT sd.name, op.appOperationName, sd.version, jx.httpMethod, "
			+ " jx.sourceRequestFileData, op.inputFormatType "
			+ " FROM ServiceDefinition sd"
			+ " LEFT JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " LEFT JOIN Json2JsonServiceDefinition jx ON jx.serviceId = sd.id AND jx.operationId = op.id "
			+ " WHERE op.id = :operationId ";

	@Query(value = GET_JSON_DETAILS)
	public List<Object[]> retrieveJsonDetails(@Param("operationId") String operationId);

	public static final String GET_XML_DETAILS = "SELECT sd.name, op.appOperationName, sd.version, jx.httpMethod, "
			+ " jx.sourceRequestFileData "
			+ " FROM ServiceDefinition sd "
			+ " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " INNER JOIN JsonToXML jx ON jx.serviceID = sd.id AND jx.operationID = op.id "
			+ " WHERE op.id = :operationId ";

	@Query(value = GET_XML_DETAILS)
	public List<Object[]> retrieveXMLDetails(@Param("operationId") String operationId);

	public static final String GET_DB_DETAILS = "SELECT sd.name, op.appOperationName, sd.version"
			+ " FROM ServiceDefinition sd " + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " WHERE op.id = :operationId ";

	@Query(value = GET_DB_DETAILS)
	public List<Object[]> retrieveDBDetails(@Param("operationId") String operationId);

	public static final String GET_JSON2ISO_DETAILS = "SELECT sd.name, op.appOperationName, sd.version, 'POST' as httpMethod, "
			+ " iso.sourceRequestFileData "
			+ " FROM ServiceDefinition sd"
			+ " LEFT JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " LEFT JOIN IsoMapping iso ON iso.serviceId = sd.id AND iso.operationId = op.id "
			+ " WHERE op.id = :operationId ";

	@Query(value = GET_JSON2ISO_DETAILS)
	public List<Object[]> retrieveJsonISODetails(@Param("operationId") String operationId);
}
