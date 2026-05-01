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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.finscape.configurator.service.BillerReceiptService;
import com.finscape.configurator.service.BillerReportExporter;
import com.finscape.commonlib.model.BillerReceiptEntity;
import com.finscape.commonlib.request.BillerReceiptSearch;
import com.finscape.commonlib.request.BillerReportRequest;

@RestController
@RequestMapping("/billerReceipt")
@CrossOrigin
public class BillerReceiptReportController {

	@Autowired
	BillerReceiptService billerService;

	@PostMapping(value = "/search", produces = "application/json")
	public Map<String, Object> findPaginated(@RequestBody BillerReceiptSearch recordSearch) {
		Pageable paging = PageRequest.of(recordSearch.getPage(), recordSearch.getSize());
		return billerService.findPaginated(recordSearch, paging);
	}

	@PostMapping(value = "/download")
	public ResponseEntity<String> exportToExcel(@RequestBody BillerReportRequest billerReportReq,
			HttpServletResponse response) throws IOException {
		response.setContentType("application/octet-stream");

		String headerKey = HttpHeaders.CONTENT_DISPOSITION;
		String headerValue = "attachment; filename=Biller_Report.xlsx";
		response.setHeader(headerKey, headerValue);

		final HttpHeaders headers = new HttpHeaders();
		headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Biller_Report.xlsx");
		headers.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.CONTENT_DISPOSITION);

		Iterable<BillerReceiptEntity> listBillerReport = billerService.getBillerReport(billerReportReq);
		try {

			BillerReportExporter excelExporter = new BillerReportExporter(listBillerReport);

			excelExporter.export(response);
		} catch (Exception e) {
			return new ResponseEntity<String>(
					"{\"status\": \"failure\", \"message\":\"" + e + "Fail to Download the Biller Report..!\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);

		}
		return new ResponseEntity<String>("{\"success\":\"Biller Report Downloaded Successfully..!\"}",
				new HttpHeaders(), HttpStatus.OK);

	}

	@GetMapping(value = "/getbillername")
	public ResponseEntity<List<Object>> getAllServices() {
		List<Object> list = billerService.getAllServices();
		return new ResponseEntity<List<Object>>(list, new HttpHeaders(), HttpStatus.OK);
	}

}
