package com.finscape.xmltransformer.audit.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.finscape.xmltransformer.audit.model.ServiceLog;

public interface ServiceLogRepository extends JpaRepository<ServiceLog, String> {

}
