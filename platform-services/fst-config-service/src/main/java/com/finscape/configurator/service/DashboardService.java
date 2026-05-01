package com.finscape.configurator.service;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.finscape.commonlib.model.ChartColors;
import com.finscape.commonlib.repository.ColorCodeRepository;
import com.finscape.commonlib.repository.DashboardRepository;
import com.finscape.commonlib.request.DashboardFilter;
import com.finscape.commonlib.request.OperationWiseMetrics;
import com.finscape.commonlib.response.APIAccCntDataSet;
import com.finscape.commonlib.response.APIAccCntResultSet;
import com.finscape.commonlib.response.APIAccessCount;
import com.finscape.commonlib.response.APIFailureCount;
import com.finscape.commonlib.response.APIFailureCountDataset;
import com.finscape.commonlib.response.APIFailureCountRS;
import com.finscape.commonlib.response.APISuccessCount;
import com.finscape.commonlib.response.APISuccessCountDataset;
import com.finscape.commonlib.response.APISuccessCountRS;
import com.finscape.commonlib.response.ConnectorHitCount;
import com.finscape.commonlib.response.ConnectorHitCountDataset;
import com.finscape.commonlib.response.ConnectorHitCountRS;
import com.finscape.commonlib.response.ThirdPartyAPIResponseMetrics;


@Service
public class DashboardService {
	
	Logger logger = LoggerFactory.getLogger(DashboardService.class);
	
	@Autowired
	DashboardRepository dashboardRepository;
	
	@Autowired
	ColorCodeRepository colorCodeRepository;
	
	@Value("${spring.datasource.driver-class-name}")
	private String dbName;  
	  
	public List<OperationWiseMetrics> getOperationWiseMetrics(DashboardFilter dashboardFilter) {
		List< OperationWiseMetrics > result = new ArrayList<>();
		try {
			DecimalFormat f = new DecimalFormat("#0.00");
			List<Object[]> result1 = dashboardRepository.getOperationWiseMetrics(dashboardFilter, dbName);
			for (Object[] obj : result1) {
				OperationWiseMetrics operationWiseMetrics = new OperationWiseMetrics();
				operationWiseMetrics.setOperation(obj[0] != null ? obj[0].toString() : "");
				
				double avg = 0, max=0, min=0, total=0;
				if (obj[1] != null) {
					total =  Double.parseDouble(obj[1].toString());
				}
				if (obj[2] != null) {
					avg =  Double.parseDouble(obj[2].toString());
				}
				if (obj[3] != null) {
					max =  Double.parseDouble(obj[3].toString());
				}
				if (obj[4] != null) {
					min =  Double.parseDouble(obj[4].toString() );
				}
				operationWiseMetrics.setTotal(obj[1] != null ? f.format(total) : "");
				operationWiseMetrics.setAvg(obj[2] != null ? f.format(avg): "");
				operationWiseMetrics.setMax(obj[3] != null ? f.format(max) : "");
				operationWiseMetrics.setMin(obj[4] != null ? f.format(min) : "");
				operationWiseMetrics.setCount(obj[5] != null ? obj[5].toString() : "");
				result.add(operationWiseMetrics);
			}

		} catch (Exception e) {
			logger.error("Unable to get operation wise metrics due to :: ",e);
		}
		
		return result;
	}
	
	public List<ThirdPartyAPIResponseMetrics> getThirdPartyAPIResponseMetrics(DashboardFilter dashboardFilter) {
		
		List< ThirdPartyAPIResponseMetrics > result = new ArrayList<>();
		DecimalFormat f = new DecimalFormat("#0.00");

		try {
			List<Object[]> result1 =  dashboardRepository.getThirdPartyAPIResponseMetrics(dashboardFilter, dbName);
			
			for (Object[] obj : result1) {
				ThirdPartyAPIResponseMetrics operationWiseMetrics = new ThirdPartyAPIResponseMetrics();
				operationWiseMetrics.setService( obj[0] != null ? obj[0].toString() : "");
				double avg = 0, max=0, min=0, total=0;
				if (obj[1] != null) {
					total =  Double.parseDouble(obj[1].toString());
				}
				if (obj[2] != null) {
					avg =  Double.parseDouble(obj[2].toString());
				}
				if (obj[3] != null) {
					max =  Double.parseDouble(obj[3].toString());
				}
				if (obj[4] != null) {
					min =  Double.parseDouble(obj[4].toString() );
				}
				operationWiseMetrics.setTotal(obj[1] != null ? f.format(total) : "");
				operationWiseMetrics.setAvg(obj[2] != null ? f.format(avg): "");
				operationWiseMetrics.setMax(obj[3] != null ? f.format(max) : "");
				operationWiseMetrics.setMin(obj[4] != null ? f.format(min) : "");
				operationWiseMetrics.setCount(obj[5] != null ? obj[5].toString() : "");
				result.add(operationWiseMetrics);
			}
			
		} catch (Exception e) {
			logger.error("Unable to get third party api response metrics due to :: ", e);
		}
		
		return result;
	}
	
	public APIAccessCount getAPIAccessCount(DashboardFilter dashboardFilter) {
		APIAccessCount apiAccessCount = new APIAccessCount();
		
		try {
			List<Object[]> resultSet1 = dashboardRepository.getAPIAccessCount(dashboardFilter, dbName);
			List<APIAccCntResultSet> resultSet = new ArrayList<>();
			
			for (Object[] obj : resultSet1) {
				APIAccCntResultSet operationWiseMetrics = new APIAccCntResultSet();
				operationWiseMetrics.setRownumber(Integer.parseInt(obj[0].toString()));
				operationWiseMetrics.setCount(obj[1] != null ? Integer.parseInt(obj[1].toString()) : 0);
				operationWiseMetrics.setOperationname( obj[2] != null ? obj[2].toString() : "");
				operationWiseMetrics.setDate1( obj[3] != null ? (Date) obj[3] : null);
				resultSet.add(operationWiseMetrics);
			}
			
			if(resultSet!=null && resultSet.size()>0) {
				// prepare dates list
				List<String> labels = new ArrayList<String>();
				for(APIAccCntResultSet rs: resultSet) {
					if(!labels.contains(rs.getDate1().toString())) {
						String input = rs.getDate1().toString();
						String output = input.substring(0, 10);
						labels.add(output);
					}
				}
				
				apiAccessCount.setLabels(labels);
				
				// prepare data set
				List<APIAccCntDataSet> datasets = new ArrayList<APIAccCntDataSet>();
				
				for(APIAccCntResultSet rs: resultSet) {
					APIAccCntDataSet dataSet = getExistingDataSet(rs.getOperationname(),datasets);
					boolean isNew=false;
					
					if(dataSet==null) {
						isNew=true;
						dataSet = new APIAccCntDataSet();
						dataSet.setLabel(rs.getOperationname());
					}
					
					if(checkContains(labels,rs.getDate1().toString()))
						dataSet.getData().add(rs.getCount().intValue());
					else 
						dataSet.getData().add(0);
					if(isNew) {
						datasets.add(dataSet);
					}
				}
				
				apiAccessCount.setDatasets(datasets);
				
				// prepare color codes
				List<ChartColors> colors = colorCodeRepository.findAll();
				
				List<Map<String, String>> colorCodes = new ArrayList<Map<String,String>>();
				for(ChartColors cColor: colors) {
					Map<String,String> colorMap = new HashMap<String, String>();
					colorMap.put("borderColor", cColor.getColorCode());
					colorCodes.add(colorMap);
				}
				
				apiAccessCount.setColors(colorCodes);
			
			
			}
		} catch (Exception e) {
			logger.error("Unable to get api access count due to :: ",e);
		}
		
		return apiAccessCount;
	}
	
	public APISuccessCount getAPISuccessCount(DashboardFilter dashboardFilter) {
		APISuccessCount apiSuccessCount = new APISuccessCount();
		List<Object[]> resultSet1 = dashboardRepository.getAPISuccessCount(dashboardFilter, dbName);
		List<APISuccessCountRS> resultSet = new ArrayList<>();
		
		for (Object[] obj : resultSet1) {
			APISuccessCountRS operationWiseMetrics = new APISuccessCountRS();
			operationWiseMetrics.setCount(obj[1] != null ? Integer.parseInt(obj[1].toString()) : 0);
			operationWiseMetrics.setOperationname( obj[0] != null ? obj[0].toString() : "");
			resultSet.add(operationWiseMetrics);
		}
		
		//labels
		if(resultSet!=null && !resultSet.isEmpty()) {
			APISuccessCountDataset dataSet = new APISuccessCountDataset();
			for(APISuccessCountRS result: resultSet) {
				apiSuccessCount.getLabels().add(result.getOperationname());
				dataSet.getData().add(result.getCount().intValue());
			}
			dataSet.setLabel("Success Count");
			apiSuccessCount.getDatasets().add(dataSet);
		}
		
		return apiSuccessCount;
	}
	
	public APIFailureCount getAPIFailureCount(DashboardFilter dashboardFilter) {
		APIFailureCount apiFailureCount = new APIFailureCount();
		List<Object[]> resultSet1 = dashboardRepository.getAPIFailureCount(dashboardFilter, dbName);
		List<APIFailureCountRS> resultSet = new ArrayList<>();
		
		for (Object[] obj : resultSet1) {
			APIFailureCountRS operationWiseMetrics = new APIFailureCountRS();
			operationWiseMetrics.setCount(obj[1] != null ? Integer.parseInt(obj[1].toString()) : 0);
			operationWiseMetrics.setOperationname( obj[0] != null ? obj[0].toString() : "");
			resultSet.add(operationWiseMetrics);
		}
		
		
		//labels
		if(resultSet!=null && !resultSet.isEmpty()) {
			APIFailureCountDataset dataSet = new APIFailureCountDataset();
			for(APIFailureCountRS result: resultSet) {
				apiFailureCount.getLabels().add(result.getOperationname());
				dataSet.getData().add(result.getCount().intValue());
			}
			dataSet.setLabel("Failure Count");
			apiFailureCount.getDatasets().add(dataSet);
		}
		
		return apiFailureCount;
	}
	
	public ConnectorHitCount getConnectorHitCount(DashboardFilter dashboardFilter) {
		ConnectorHitCount connectorHitCount = new ConnectorHitCount();
		List<ConnectorHitCountRS> resultSet = new ArrayList<>();
		List<Object[]> resultSet1 = dashboardRepository.getConnectorHitCount(dashboardFilter, dbName);
		
		for (Object[] obj : resultSet1) {
			ConnectorHitCountRS operationWiseMetrics = new ConnectorHitCountRS();
			operationWiseMetrics.setConnector( obj[0] != null ? obj[0].toString()  : "");
			operationWiseMetrics.setCount( obj[1] != null ? Integer.parseInt(obj[1].toString()) : 0);
			resultSet.add(operationWiseMetrics);
		}
		
		//labels
		if(resultSet!=null && !resultSet.isEmpty()) {
			ConnectorHitCountDataset dataSet = new ConnectorHitCountDataset();
			for(ConnectorHitCountRS result: resultSet) {
				connectorHitCount.getLabels().add(result.getConnector());
				dataSet.getData().add(result.getCount().intValue());
			}
			dataSet.setLabel("Connector Hit Count");
			connectorHitCount.getDatasets().add(dataSet);
		}
		
		return connectorHitCount;
	}

	private APIAccCntDataSet getExistingDataSet(String operationName, List<APIAccCntDataSet> datasets) {
		if(datasets!=null && !datasets.isEmpty()) {
			for(APIAccCntDataSet dataSet: datasets) {
				if(dataSet!=null && dataSet.getLabel().equalsIgnoreCase(operationName)) {
					return dataSet;
				}
			}
		}
		
		return null;
	}

	private boolean checkContains(List<String> labels, String date) {
		if(labels!=null && !labels.isEmpty()) {
			for(String label: labels) {
				if(label.equalsIgnoreCase(date)) {
					return true;
				}
			}
		}
		return false;
	}
}
