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
import com.finscape.commonlib.dto.BillerReceiptDTO;
import com.finscape.commonlib.model.BillerReceiptEntity;
import com.finscape.commonlib.repository.BillerReceiptRepository;
import com.finscape.commonlib.repository.BillerReceiptSpecification;
import com.finscape.commonlib.request.BillerReceiptSearch;
import com.finscape.commonlib.request.BillerReportRequest;

import lombok.extern.log4j.Log4j2;

@Service
@Log4j2
public class BillerReceiptService {

	@Autowired
	BillerReceiptRepository billerReportRepository;

	public Map<String, Object> findPaginated(@Valid BillerReceiptSearch billerReceiptSearch, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		BillerReceiptSpecification spec = new BillerReceiptSpecification(billerReceiptSearch);
		Page<BillerReceiptEntity> pageResult = null;
		Page<BillerReceiptDTO> dtos;
		Map<String, Object> response = new HashMap<>();

		try {

			pageResult = billerReportRepository.findAll(spec, paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, BillerReceiptDTO.class));

			response.put("billerReceiptDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;

	}

	public Iterable<BillerReceiptEntity> getBillerReport(BillerReportRequest billerReportReq) {
		LocalDateTime start = LocalDateTime.of(billerReportReq.getStartDate(), LocalTime.of(0, 0, 0));
		LocalDateTime end = LocalDateTime.of(billerReportReq.getEndDate(), LocalTime.of(23, 59, 59));

		List<BillerReceiptEntity> data = null;

		try {

			if (billerReportReq.getBillerName() == null || billerReportReq.getBillerName().length() == 0
					|| billerReportReq.getBillerName().isEmpty()) {
				data = billerReportRepository.getBillerReportDetailsDt(start, end);

			} else {
				data = billerReportRepository.getBillerReportDetails(billerReportReq.getBillerName(), start, end);
			}
		} catch (Exception e) {
			log.error("Unable to get Biller Details due to :: ", e);
		}

		return data;
	}

	public List<Object> getAllServices() {
		List<Object> result = null;
		try {
			result = billerReportRepository.getAllBillerDetails();

		} catch (Exception e) {
			e.printStackTrace();
			log.error("Unable to get Biller name due to :: ", e);
		}
		return result;
	}
}
