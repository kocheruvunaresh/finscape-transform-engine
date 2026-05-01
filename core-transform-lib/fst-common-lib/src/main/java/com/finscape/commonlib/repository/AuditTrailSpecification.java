package com.finscape.commonlib.repository;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;

import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.request.AuditTrailSearch;

public class AuditTrailSpecification implements Specification<AuditTrail> {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private AuditTrailSearch criteria;

	public AuditTrailSpecification(AuditTrailSearch auditSearch) {
		this.criteria = auditSearch;
	}

	@Override
	public Predicate toPredicate(Root<AuditTrail> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
		Path<Date> createDate = root.get("createdDate");
		Path<String> serviceName = root.get("serviceName");
		Path<String> operationName = root.get("operationName");

		final List<Predicate> predicates = new ArrayList<>();

		if (criteria.getStartDate() != null && criteria.getEndDate() != null) {
			predicates.add(
					cb.between(createDate, atStartOfDay(criteria.getStartDate()), atEndOfDay(criteria.getEndDate())));
		}
		if ((criteria.getServiceName() != null) && (!criteria.getServiceName().isEmpty())) {
			predicates.add(cb.like(cb.lower(serviceName), "%" + criteria.getServiceName().toLowerCase() + "%"));
		}
		if ((criteria.getOperationName() != null) && (!criteria.getOperationName().isEmpty())) {
			predicates.add(cb.like(cb.lower(operationName), "%" + criteria.getOperationName().toLowerCase() + "%"));
		}

		query.orderBy(cb.desc(createDate));
		return cb.and(predicates.toArray(new Predicate[predicates.size()]));
	}

	public static Date atStartOfDay(Date date) {
		LocalDateTime localDateTime = dateToLocalDateTime(date);
		LocalDateTime startOfDay = localDateTime.with(LocalTime.MIN);
		return localDateTimeToDate(startOfDay);
	}

	public static Date atEndOfDay(Date date) {
		LocalDateTime localDateTime = dateToLocalDateTime(date);
		LocalDateTime endOfDay = localDateTime.with(LocalTime.MAX);
		return localDateTimeToDate(endOfDay);
	}

	private static Date localDateTimeToDate(LocalDateTime localDateTime) {
		return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
	}

	private static LocalDateTime dateToLocalDateTime(Date date) {
		return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
	}
}