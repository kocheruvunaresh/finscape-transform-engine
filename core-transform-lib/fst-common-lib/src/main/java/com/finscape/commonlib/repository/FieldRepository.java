package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.finscape.commonlib.model.FieldList;

public interface FieldRepository extends JpaRepository<FieldList, String>{
//	  Set<FieldList> findByClassMetadata(ClassMetadata classMetadata);
}
