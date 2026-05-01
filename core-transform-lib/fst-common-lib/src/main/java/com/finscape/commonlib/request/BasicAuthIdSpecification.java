package com.finscape.commonlib.request;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;

import com.finscape.commonlib.model.BasicAuthUsersEntity;
import com.finscape.commonlib.request.BasicAuthSearch;

public class BasicAuthIdSpecification implements Specification<BasicAuthUsersEntity> {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private BasicAuthSearch criteria;

	public BasicAuthIdSpecification(BasicAuthSearch userSearch) {
		this.criteria = userSearch;
	}

	@Override
	public Predicate toPredicate(Root<BasicAuthUsersEntity> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
		Path<String> userId = root.get("userId");
		final List<Predicate> predicates = new ArrayList<>();
		if (criteria.getUserId() != 0) {
			predicates.add(cb.equal(userId, criteria.getUserId()));
		}

		query.orderBy(cb.desc(userId));
		return cb.and(predicates.toArray(new Predicate[predicates.size()]));
	}
}