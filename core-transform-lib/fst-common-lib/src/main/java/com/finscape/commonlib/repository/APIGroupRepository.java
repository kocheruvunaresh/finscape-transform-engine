package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.APIGroup;

@Repository
public interface APIGroupRepository extends JpaRepository<APIGroup, Integer> {
	public APIGroup findByNameAndCategoryId(String name,Integer categoryId);
}
