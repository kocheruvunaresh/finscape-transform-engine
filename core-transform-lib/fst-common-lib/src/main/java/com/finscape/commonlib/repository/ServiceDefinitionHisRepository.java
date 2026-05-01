package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.ServiceDefinitionHistory;

@Repository
public interface ServiceDefinitionHisRepository extends JpaRepository<ServiceDefinitionHistory, Long>{

}
