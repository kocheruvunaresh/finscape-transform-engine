package com.finscape.commonlib.repository;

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

public class BasicAuthSpecification implements Specification<BasicAuthUsersEntity> {

	private static final long serialVersionUID = 8679884794068943420L;
	
	private BasicAuthSearch criteria;

	public BasicAuthSpecification(BasicAuthSearch userSearch) {
		this.criteria = userSearch;
	}

	@Override
	public Predicate toPredicate(Root<BasicAuthUsersEntity> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
		Path<String> username = root.get("username");
		Path<Integer> userId = root.get("userId");

		final List<Predicate> predicates = new ArrayList<>();

		if ((criteria.getUsername() != null) && (!criteria.getUsername().isEmpty())) {
			predicates.add(cb.like(cb.lower(username), "%" + criteria.getUsername().toLowerCase() + "%"));
		}
		if (criteria.getUserId() != null && criteria.getUserId() >0 ) {
			predicates.add(cb.equal( userId,  criteria.getUserId()));
		}

		query.orderBy(cb.desc(root.get("userId")));

		return cb.and(predicates.toArray(new Predicate[predicates.size()]));
	}

}