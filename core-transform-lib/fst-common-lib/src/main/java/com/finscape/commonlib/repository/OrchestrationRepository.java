package com.finscape.commonlib.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.OrchestrationEntity;

@Repository
@Transactional
public interface OrchestrationRepository extends JpaRepository<OrchestrationEntity, String> {

	public Optional<OrchestrationEntity> findByServiceIdAndOperationId(String serviceId, String operationId);

	public int deleteByServiceIdAndOperationId(String serviceId, String operationId);

	public int deleteByOrchOperationId(String orchOperationId);

	public int deleteByOrchOperationIdAndOperationIdAndApiSequence(String orchOperationId, String operationId, int apiSequence);
	
	public static final String GET_ORCHOPERATION_DETAILS = "SELECT orch.id, orch.serviceId, orch.operationId,"
            + " orch.orchServiceId, orch.orchOperationId, orch.apiSequence, orch.retryCount, orch.processLogicFilename, "
            + " sd.name, sd.version, op.appOperationName, orch.prePostSetlogic "
            + " FROM ServiceDefinition sd "
            + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
            + " INNER JOIN OrchestrationEntity orch ON orch.orchServiceId = sd.id AND orch.orchOperationId = op.id "
            + " WHERE orch.operationId = :operationId  order by orch.apiSequence" ;

	@Query(value = GET_ORCHOPERATION_DETAILS)
	public List<Object[]> retrieveOrchDetails(@Param("operationId") String operationId );

	public List<OrchestrationEntity> findByServiceId(String serviceID);
	
	public OrchestrationEntity findByOrchOperationIdAndOperationIdAndApiSequence(String orchOperationId, String operationId, int apiSequence);
	
}
