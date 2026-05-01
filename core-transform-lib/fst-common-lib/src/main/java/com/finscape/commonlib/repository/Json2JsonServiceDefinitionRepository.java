package com.finscape.commonlib.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.Json2JsonServiceDefinition;
import com.finscape.commonlib.model.StatusType;

@Transactional
@Repository
public interface Json2JsonServiceDefinitionRepository extends JpaRepository<Json2JsonServiceDefinition, String> {
	
	public List<Json2JsonServiceDefinition> findByNameContainsAllIgnoreCaseAndStatusInOrderByNameAsc(String name,
			@Nullable Set<StatusType> states);

	public List<Json2JsonServiceDefinition> findAllByStatusInOrderByNameAsc(@Nullable Set<StatusType> states);

	public Optional<Json2JsonServiceDefinition> findByServiceIdAndOperationId(String serviceId, String operationId);

	@Modifying(clearAutomatically = true)
	@Query(value = "update Json2JsonServiceDefinition set enableDRURL=:status where id=:id", nativeQuery = false)
	public void enableDR(@Param("id") String id, @Param("status") String status);

	public static final String GET_JSON_SERVICE_DETAILS = "SELECT sd.name, op.appOperationName, sd.version "
            + " FROM ServiceDefinition sd "
            + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
            + " INNER JOIN Json2JsonServiceDefinition jx ON jx.serviceId = sd.id AND jx.operationId = op.id "
            + " WHERE jx.id= :id " ;

	@Query(value = GET_JSON_SERVICE_DETAILS)
	public List<Object[]> retrieveJsonServiceDetails(@Param("id") String id );

	public static final String GET_XML_SERVICE_DETAILS = "SELECT sd.name, op.appOperationName, sd.version "
            + " FROM ServiceDefinition sd "
            + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
            + " INNER JOIN JsonToXML jx ON jx.serviceID = sd.id AND jx.operationID = op.id "
            + " WHERE jx.id= :id " ;

	@Query(value = GET_XML_SERVICE_DETAILS)
	public List<Object[]> retrieveXMLServiceDetails(@Param("id") String id );
	

}
