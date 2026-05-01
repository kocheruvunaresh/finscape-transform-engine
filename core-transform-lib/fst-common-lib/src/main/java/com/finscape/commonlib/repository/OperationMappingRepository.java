
package com.finscape.commonlib.repository;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.OperationMapping;

@Repository
@Transactional
public interface OperationMappingRepository extends JpaRepository< OperationMapping, String >
{
    public OperationMapping findByOperationIdAndServiceId( String operationId, String serviceId );
}
