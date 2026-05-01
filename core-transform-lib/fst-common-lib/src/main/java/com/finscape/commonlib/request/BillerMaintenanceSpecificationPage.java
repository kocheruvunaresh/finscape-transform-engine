package com.finscape.commonlib.request;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;

import com.finscape.commonlib.model.BillerMaintenanceEntity;

public class BillerMaintenanceSpecificationPage implements Specification<BillerMaintenanceEntity> {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private BillerMaintenanceSearch criteria;

	public BillerMaintenanceSpecificationPage(BillerMaintenanceSearch search) {
		this.criteria = search;
	}

	@Override
	public Predicate toPredicate(Root<BillerMaintenanceEntity> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
		Path<Long> id = root.get("id");
		Path<String> billerName = root.get("billerName");
		Path<String> billerDesc = root.get("billerDesc");
		Path<String> validationOperationId = root.get("validationOperationId");
		Path<String> validationServiceId = root.get("validationServiceId");

		final List<Predicate> predicates = new ArrayList<>();

		if (criteria.getId() != 0) {
			predicates.add(cb.equal(id, criteria.getId()));
		}
		if ((criteria.getBillerName() != null) && (!criteria.getBillerName().isEmpty())) {
			predicates.add(cb.like(cb.lower(billerName), "%" + criteria.getBillerName().toLowerCase() + "%"));
		}
		if ((criteria.getBillerDesc() != null) && (!criteria.getBillerDesc().isEmpty())) {
			predicates.add(cb.like(cb.lower(billerDesc), "%" + criteria.getBillerDesc().toLowerCase() + "%"));
		}
		if ((criteria.getValidationOperationId() != null) && (!criteria.getValidationOperationId().isEmpty())) {
			predicates.add(cb.like(cb.lower(validationOperationId),
					"%" + criteria.getValidationOperationId().toLowerCase() + "%"));
		}
		if ((criteria.getValidationServiceId() != null) && (!criteria.getValidationServiceId().isEmpty())) {
			predicates.add(cb.like(cb.lower(validationServiceId),
					"%" + criteria.getValidationServiceId().toLowerCase() + "%"));
		}

		query.orderBy(cb.desc(id));
		return cb.and(predicates.toArray(new Predicate[predicates.size()]));
	}
}