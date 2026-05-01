package com.finscape.commonlib.repository;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import com.finscape.commonlib.model.TransferTypeEntity;
import com.finscape.commonlib.request.TransferTypeSearch;

public class TransferTypeSpecification implements Specification<TransferTypeEntity> {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private TransferTypeSearch criteria;

	public TransferTypeSpecification(TransferTypeSearch paymentSearch) {
		this.criteria = paymentSearch;
	}

	@Override
	public Predicate toPredicate(Root<TransferTypeEntity> root, CriteriaQuery<?> query, CriteriaBuilder cb) {

		final List<Predicate> predicates = new ArrayList<>();
		query.orderBy(cb.desc(root.get("id")));
		return cb.and(predicates.toArray(new Predicate[predicates.size()]));
	}
}