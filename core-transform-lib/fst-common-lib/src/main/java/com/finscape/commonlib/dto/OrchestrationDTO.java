package com.finscape.commonlib.dto;

import com.finscape.commonlib.model.HTTPMethod;
import com.finscape.commonlib.model.ServiceType;

import lombok.Data;

@Data
public class OrchestrationDTO
{
    // Service
    
    private String serviceName;
    
    private String serviceID;
    
    private double version;
    
    private ServiceType serviceType;
    
    // Operation
    
    private String operationID;
    
    private String appOperationName;
    
    private String id;
    
    // ORCHESTRATION
    
    private HTTPMethod httpMethod;

	private String orchServiceId;

	private String orchOperationId;
	
	private String orchServiceName;

	private String orchOperationName;

	private double orchVersion;

	private int apiSequence;

	private int retryCount;

	private String processLogicFilename;

	private String apiManagerUrl;

	private String prePostSetlogic;

}
