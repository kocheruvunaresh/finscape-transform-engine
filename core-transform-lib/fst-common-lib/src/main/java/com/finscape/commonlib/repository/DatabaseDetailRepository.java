package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.finscape.commonlib.model.DatabaseDetails;

public interface DatabaseDetailRepository extends JpaRepository<DatabaseDetails, String> {
	
	DatabaseDetails findByServiceId(String serviceID);

}
