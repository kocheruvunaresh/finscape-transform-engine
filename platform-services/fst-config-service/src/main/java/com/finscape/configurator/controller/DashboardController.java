package com.finscape.configurator.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.finscape.configurator.service.DashboardService;
import com.finscape.commonlib.request.DashboardFilter;
import com.finscape.commonlib.request.OperationWiseMetrics;
import com.finscape.commonlib.response.APIAccessCount;
import com.finscape.commonlib.response.APIFailureCount;
import com.finscape.commonlib.response.APISuccessCount;
import com.finscape.commonlib.response.ConnectorHitCount;
import com.finscape.commonlib.response.ThirdPartyAPIResponseMetrics;

@RestController
@RequestMapping("/dashboard")
@CrossOrigin
public class DashboardController {

	@Autowired 
	DashboardService dashboardService;
	
	@PostMapping("/operationWiseMetrics")
	public ResponseEntity<List<OperationWiseMetrics>> getOperationWiseMetrics(@RequestBody DashboardFilter dashboardFilter){
		List<OperationWiseMetrics> result = dashboardService.getOperationWiseMetrics(dashboardFilter);
		return new ResponseEntity<List<OperationWiseMetrics>>(result, new HttpHeaders(), HttpStatus.OK);
	}
	
	@PostMapping("/thirdPartyAPIResponseMetrics")
	public ResponseEntity<List<ThirdPartyAPIResponseMetrics>> getThirdPartyAPIResponseMetrics(@RequestBody DashboardFilter dashboardFilter){
		List<ThirdPartyAPIResponseMetrics> result = dashboardService.getThirdPartyAPIResponseMetrics(dashboardFilter);
		return new ResponseEntity<List<ThirdPartyAPIResponseMetrics>>(result, new HttpHeaders(), HttpStatus.OK);
	}
	
	@PostMapping("/apiAccessCount")
	public ResponseEntity<APIAccessCount> getAPIAccessCount(@RequestBody DashboardFilter dashboardFilter){
		APIAccessCount result = dashboardService.getAPIAccessCount(dashboardFilter);
		return new ResponseEntity<APIAccessCount>(result, new HttpHeaders(), HttpStatus.OK);
	}
	
	@PostMapping("/apiSuccessCount")
	public ResponseEntity<APISuccessCount> getAPISuccessCount(@RequestBody DashboardFilter dashboardFilter){
		APISuccessCount result = dashboardService.getAPISuccessCount(dashboardFilter);
		return new ResponseEntity<APISuccessCount>(result, new HttpHeaders(), HttpStatus.OK);
	}
	
	@PostMapping("/apiFailureCount")
	public ResponseEntity<APIFailureCount> getAPIFailureCount(@RequestBody DashboardFilter dashboardFilter){
		APIFailureCount result = dashboardService.getAPIFailureCount(dashboardFilter);
		return new ResponseEntity<APIFailureCount>(result, new HttpHeaders(), HttpStatus.OK);
	}
	
	@PostMapping("/apiConnectorHitCount")
	public ResponseEntity<ConnectorHitCount> getConnectorHitCount(@RequestBody DashboardFilter dashboardFilter){
		ConnectorHitCount result = dashboardService.getConnectorHitCount(dashboardFilter);
		return new ResponseEntity<ConnectorHitCount>(result, new HttpHeaders(), HttpStatus.OK);
	}
}
