package com.finscape.commonlib.repository;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import com.finscape.commonlib.model.UserRole;
import com.finscape.commonlib.request.RoleSearch;

public class RoleSpecification implements Specification<UserRole> {

	private static final long serialVersionUID = 1L;
	private RoleSearch criteria;

	public RoleSpecification(RoleSearch roleSearch) {
		this.criteria = roleSearch;
	}

	@Override
	public Predicate toPredicate(Root<UserRole> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
		final List<Predicate> predicates = new ArrayList<>();
		query.orderBy(cb.desc(root.get("roleId")));

		return cb.and(predicates.toArray(new Predicate[predicates.size()]));
	}
}