package com.finscape.commonlib.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.SwiftTransferDefinition;

@Repository
public interface SwiftAdapterRepository extends JpaRepository<SwiftTransferDefinition, Integer> {

	Optional<SwiftTransferDefinition> findByServiceIdAndOperationId(String serviceID, String operationId);

	public List<SwiftTransferDefinition> findByEnabledTrue();

	@Query(value = "SELECT max(id) FROM swift_transfer_definition", nativeQuery = true)
	Integer getNextId();

}
