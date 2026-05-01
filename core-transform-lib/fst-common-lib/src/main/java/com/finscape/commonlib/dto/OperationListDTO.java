package com.finscape.commonlib.dto;

import lombok.Data;

@Data
public class OperationListDTO {

	private String operationId;

	private String apiName;
	
	private String appOperationName;
	
	private String apiDescription;
	
	private String name;

	private String soapAction;

	private String servicedefinition_serviceid;

	private String requestClass;

	private String responseClass;

	private String serverURL;

}