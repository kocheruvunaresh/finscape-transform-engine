package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.StaticPropertyHistoryEntity;

@Transactional
@Repository
public interface StaticPropHistoryRepo
		extends JpaRepository<StaticPropertyHistoryEntity, Long>, JpaSpecificationExecutor<StaticPropertyHistoryEntity> {

}
