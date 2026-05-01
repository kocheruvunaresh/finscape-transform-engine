package com.finscape.commonlib.repository;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.UserRoleHistoryEntity;

@Repository
@Transactional
public interface UserRoleHistroryRepository extends JpaRepository<UserRoleHistoryEntity, Long>, JpaSpecificationExecutor<UserRoleHistoryEntity>{

}
