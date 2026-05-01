package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.BasicAuthOperation;

@Transactional
@Repository
public interface BasicAuthOperationRepository
		extends JpaRepository<BasicAuthOperation, Integer>, JpaSpecificationExecutor<BasicAuthOperation> {

	@Transactional
	@Modifying
	@Query(value = "delete from basicauth_operation where id = :id ", nativeQuery = true)
	void deleteData(@Param(value = "id") Integer id );

}
