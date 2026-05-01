package com.finscape.configurator.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.repository.AuditReportRepository;
import com.finscape.commonlib.repository.AuditTrailSpecification;
import com.finscape.commonlib.request.AuditTrailDTO;
import com.finscape.commonlib.request.AuditTrailRequest;
import com.finscape.commonlib.request.AuditTrailSearch;

import lombok.extern.log4j.Log4j2;

@Service
@Log4j2
public class AuditReportService {

	@Autowired
	AuditReportRepository auditRepository;

	public Map<String, Object> findPaginated(@Valid AuditTrailSearch auditTrailSearch, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		AuditTrailSpecification spec = new AuditTrailSpecification(auditTrailSearch);
		Page<AuditTrail> pageResult = null;
		Page<AuditTrailDTO> dtos;
		Map<String, Object> response = new HashMap<>();

		try {

			pageResult = auditRepository.findAll(spec, paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, AuditTrailDTO.class));

			response.put("auditDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;

	}

	public List<AuditTrail> getAuditReport(AuditTrailRequest auditTrailRequest) {
		LocalDateTime start = LocalDateTime.of(auditTrailRequest.getStartDate(), LocalTime.of(0, 0, 0));
		LocalDateTime end = LocalDateTime.of(auditTrailRequest.getEndDate(), LocalTime.of(23, 59, 59));
		List<AuditTrail> data = null;
		try {
			if (auditTrailRequest.getServiceName() == null || auditTrailRequest.getServiceName().length() == 0
					|| auditTrailRequest.getServiceName().isEmpty() || auditTrailRequest.getOperationName() == null
					|| auditTrailRequest.getOperationName().isEmpty()
					|| auditTrailRequest.getOperationName().length() == 0) {
				data = auditRepository.getAuditReportDetailsDt(start, end);
			} else {
				data = auditRepository.getAuditReportDetails(auditTrailRequest.getServiceName(),
						auditTrailRequest.getOperationName(), start, end);
			}
		} catch (Exception e) {
			log.error("Unable to get Audit Details due to :: ", e);
		}
		return data;
	}

}
