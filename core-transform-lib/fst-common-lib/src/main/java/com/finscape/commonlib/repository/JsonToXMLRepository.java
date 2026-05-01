package com.finscape.commonlib.repository;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.JsonToXML;

@Transactional
@Repository
public interface JsonToXMLRepository extends JpaRepository<JsonToXML, String> {

	JsonToXML findByServiceIDAndOperationID(String serviceID, String operationID);

	@Modifying(clearAutomatically = true)
	@Query(value = "update JsonToXML set enableDRURL=:status where id=:id", nativeQuery = false)
	public void enableDR(@Param("id") String id, @Param("status") String status);

}
