package com.finscape.commonlib.repository;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.Json2JsonServiceDefinitionHistory;

@Transactional
@Repository
public interface Json2JsonServiceDefinitionHistoryRepository extends JpaRepository<Json2JsonServiceDefinitionHistory, Long>{

}
