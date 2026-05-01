package com.finscape.commonlib.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.AuditTrail;

@Repository
@Transactional(readOnly = false)
public interface AuditReportRepository
		extends JpaRepository<AuditTrail, Long>, JpaSpecificationExecutor<AuditTrail> {

	List<AuditTrail> findByServiceNameAndOperationName(String serviceName, String operationName);

	@Query(value = "SELECT * FROM audittrail WHERE (created_date >= :startDate AND created_date <= :endDate) and service_name = :service_name and operation_name= :operation_name", nativeQuery = true)
	List<AuditTrail> getAuditReportDetails(@Param("service_name") String serviceName,
			@Param("operation_name") String operationName, @Param("startDate") LocalDateTime startDate,
			@Param("endDate") LocalDateTime endDate);

	@Query(value = "SELECT * FROM audittrail WHERE created_date >= :startDate AND created_date <= :endDate", nativeQuery = true)
	List<AuditTrail> getAuditReportDetailsDt(@Param("startDate") LocalDateTime startDate,
			@Param("endDate") LocalDateTime endDate);

}
