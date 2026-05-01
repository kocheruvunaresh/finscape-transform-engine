package com.finscape.commonlib.dto;

import java.util.HashMap;
import java.util.Map;

import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.model.StatusType;

import lombok.Data;

@Data
public class ServiceDefinitionDTO {
	// Service

	private String serviceName;

	private String serviceID;

	private String backendSystem;

	private double version;

	private StatusType status;

	private ServiceType serviceType;

	// Operation

	private String operationID;

	private String appOperationName;

	private String id;

	// JSON2JSON

	private String httpHeader;

	private String httpMethod;

	private String sourceRequestFileName;
	
	private String sourceRequestFileData;

	private String sourceResponseFileName;
	
	private String sourceResponseFileData;

	private String destinationRequestFileName;
	
	private String destinationRequestFileData;

	private String destinationResponseFileName;
	
	private String destinationResponseFileData;

	private String reqMapping;

	private String resMapping;

	private String password;

	private String requestUrl;

	private String tokenHeaders;

	private String requestHeaders;

	private String authorizationType;

	private String userName;

	private String tokenUrl;

	private String apiName;

	private String pathParams;

	private String queryParams;

	private String oauthToken;

	private String prePostSetdata;

	private String formUrlEncodedFields;

	private String drServiceUrl;

	private String drTokenURL;

	private String enableDRURL;

	private String contentType;

	private String dbParams;

	// Internal

	private boolean firstCallCompleted = false;

	private String proxyEnabledStatus;

	private String proxyIP;

	private int proxyPort;

	private Boolean manualMapping;
	
	private String sslValidationStatus;
	
	private String userId;

	private String drStatus;

	private String isoPortNo;

	private String isoHostName;

	private String isoChannelName;

	private String isoOperationType;
	
	private String inputFormatType;
	
	private String contentTypeResp;

	private String serviceUrl;

	private String authenticationScheme;
	
	 // DB Adapter
    private String databaseUrl;

    private String databaseUserName;

    private String dbPassword;

    private String databaseDriverName;

    private String databaseType;
    
    private String query;
    
	private String uri1;

	private String prefix1;

	private String uri2;

	private String prefix2;

	private String prefixValue;
	
	private Map<String, String> inpuRequestHeaders = new HashMap<>();
	
    public String getDatabaseDetails()
    {
        //@// @formatter:off
 
        return "Url = " + databaseUrl 
             + ", Username = " + databaseUserName
             + ", Password = " + dbPassword
             + ", Driver = " + databaseDriverName
             + ", Type = " + databaseType;
        
        // @formatter:on
    }

}
