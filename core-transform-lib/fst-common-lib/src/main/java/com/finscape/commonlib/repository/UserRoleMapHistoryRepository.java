package com.finscape.commonlib.repository;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.UserRoleMapHistoryEntity;


@Repository
@Transactional
public interface UserRoleMapHistoryRepository extends JpaRepository<UserRoleMapHistoryEntity, Long> {

}
