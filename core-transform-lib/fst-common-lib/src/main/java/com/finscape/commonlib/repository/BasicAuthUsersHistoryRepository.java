package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.BasicAuthUsersHistoryEntity;

//@Transactional(readOnly = true)
@Transactional
@Repository
public interface BasicAuthUsersHistoryRepository extends JpaRepository<BasicAuthUsersHistoryEntity, Long>,
		JpaSpecificationExecutor<BasicAuthUsersHistoryEntity> {
}
