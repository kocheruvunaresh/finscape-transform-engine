package com.finscape.configurator.controller;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.finscape.configurator.service.AuditReportExporter;
import com.finscape.configurator.service.AuditReportService;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.request.AuditTrailRequest;
import com.finscape.commonlib.request.AuditTrailSearch;


@RestController
@RequestMapping("/auditTrail")
@CrossOrigin
public class AuditReportController {

	@Autowired
	AuditReportService auditService;

	@PostMapping(value = "/search", produces = "application/json")
	public Map<String, Object> findPaginated(@RequestBody AuditTrailSearch recordSearch) {
		Pageable paging = PageRequest.of(recordSearch.getPage(), recordSearch.getSize());
		return auditService.findPaginated(recordSearch, paging);
	}

	@PostMapping(value = "/download")
	public ResponseEntity<String> exportToExcel(@RequestBody AuditTrailRequest auditRequest,
			HttpServletResponse response) throws IOException {
		response.setContentType("application/octet-stream");

		String headerKey = HttpHeaders.CONTENT_DISPOSITION;
		String headerValue = "attachment; filename=Audit_Report.xlsx";
		response.setHeader(headerKey, headerValue);

		final HttpHeaders headers = new HttpHeaders();
		headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Audit_Report.xlsx");
		headers.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.CONTENT_DISPOSITION);

		List<AuditTrail> listAuditReport = auditService.getAuditReport(auditRequest);
		try {
			AuditReportExporter excelExporter = new AuditReportExporter(listAuditReport);

			excelExporter.export(response);
		} catch (Exception e) {
			return new ResponseEntity<String>(
					"{\"status\": \"failure\", \"message\":\"" + e + "Fail to Download the Audit Report..!\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

		}
		return new ResponseEntity<String>("{\"success\":\"Audit Report Downloaded Successfully..!\"}",
				new HttpHeaders(), HttpStatus.OK);

	}
}
