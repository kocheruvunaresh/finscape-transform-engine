package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.OrchestrationAudit;

@Repository
public interface OrchestrationAuditRepository extends JpaRepository<OrchestrationAudit, String>{

}
