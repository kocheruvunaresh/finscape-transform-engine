package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.finscape.commonlib.model.IsoMapping;

public interface IsoMappingRepository extends JpaRepository<IsoMapping, String> {

	public IsoMapping findByServiceId(String serviceId);

	public IsoMapping findByServiceIdAndOperationId(String serviceId, String operationId);
}
