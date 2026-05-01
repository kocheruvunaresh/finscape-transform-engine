package com.finscape.commonlib.repository;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;

import com.finscape.commonlib.model.StaticPropertyEntity;
import com.finscape.commonlib.request.StaticPropertySearch;

public class StaticPropertySpecification implements Specification<StaticPropertyEntity> {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private StaticPropertySearch criteria;

	public StaticPropertySpecification(StaticPropertySearch propSearch) {
		this.criteria = propSearch;
	}

	@Override
	public Predicate toPredicate(Root<StaticPropertyEntity> root, CriteriaQuery<?> query, CriteriaBuilder cb) {

		final List<Predicate> predicates = new ArrayList<>();
		query.orderBy(cb.desc(root.get("id")));

		return cb.and(predicates.toArray(new Predicate[predicates.size()]));
	}
}