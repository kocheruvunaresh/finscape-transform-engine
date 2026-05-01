package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.OrchestrationHistoryEntity;

@Repository
@Transactional
public interface OrchestrationHistoryRepository extends JpaRepository<OrchestrationHistoryEntity, Long> {

}
