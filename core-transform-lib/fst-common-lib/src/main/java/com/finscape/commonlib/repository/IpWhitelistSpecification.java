package com.finscape.commonlib.repository;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;

import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.request.IpWhitelistSearch;

public class IpWhitelistSpecification implements Specification<IPWhitelistEntity> {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private IpWhitelistSearch criteria;

	public IpWhitelistSpecification(IpWhitelistSearch ipAdressSearch) {
		this.criteria = ipAdressSearch;
	}

	@Override
	public Predicate toPredicate(Root<IPWhitelistEntity> root, CriteriaQuery<?> query, CriteriaBuilder cb) {

		final List<Predicate> predicates = new ArrayList<>();
		query.orderBy(cb.desc(root.get("id")));

		return cb.and(predicates.toArray(new Predicate[predicates.size()]));
	}
}
