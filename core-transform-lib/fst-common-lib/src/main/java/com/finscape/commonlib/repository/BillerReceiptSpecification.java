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

import com.finscape.commonlib.model.BillerReceiptEntity;
import com.finscape.commonlib.request.BillerReceiptSearch;

public class BillerReceiptSpecification implements Specification<BillerReceiptEntity> {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private BillerReceiptSearch criteria;

	public BillerReceiptSpecification(BillerReceiptSearch billerSearch) {
		this.criteria = billerSearch;

	}

	@Override
	public Predicate toPredicate(Root<BillerReceiptEntity> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
		Path<Date> notificationDate = root.get("notificationDate");
		Path<String> billerName = root.get("billerName");

		final List<Predicate> predicates = new ArrayList<>();

		if (criteria.getStartDate() != null && criteria.getEndDate() != null) {
			predicates.add(cb.between(notificationDate, atStartOfDay(criteria.getStartDate()),
					atEndOfDay(criteria.getEndDate())));

		}
		if ((criteria.getBillerName() != null) && (!criteria.getBillerName().isEmpty())) {
			predicates.add(cb.like(cb.lower(billerName), "%" + criteria.getBillerName().toLowerCase() + "%"));
		}

		query.orderBy(cb.desc(notificationDate));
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