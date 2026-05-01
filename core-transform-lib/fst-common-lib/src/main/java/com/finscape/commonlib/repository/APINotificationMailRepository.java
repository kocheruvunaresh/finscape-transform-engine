package com.finscape.commonlib.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.finscape.commonlib.model.APINotificationMailEntity;

public interface APINotificationMailRepository extends JpaRepository<APINotificationMailEntity, Integer> {
	
	Optional<APINotificationMailEntity> findById(int id);

}
