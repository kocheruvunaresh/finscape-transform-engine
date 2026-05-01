package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.EmailAdapterEntity;

@Repository
@Transactional
public interface EmailAdapterRepository extends JpaRepository<EmailAdapterEntity, String> {

	EmailAdapterEntity findByServiceIdAndOperationId(String serviceId, String operationId);

}
