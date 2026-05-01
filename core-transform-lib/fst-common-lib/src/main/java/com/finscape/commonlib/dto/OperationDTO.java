package com.finscape.commonlib.dto;

import java.util.Date;
import java.util.Set;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
public class OperationDTO {

	private String operationId;

	private String apiName;

	private String query;

	private String apiDescription;

	private String name;

	private String soapAction;

	private String appOperationName;

	private String servicedefinition_serviceid;

	private String requestJSONLocation;

	private String responseJSONLocation;

	private String requestClass;

	private String responseClass;

	private Set<ClassMetadataDTO> classMetadata = null;

	private Json2JsonServiceDefinitionDTO json2JsonServiceDefinition;

	private Set<OrchestrationEntityDTO> orchestrationEntity;

	private String sourceRequestFileName;

	private String destinationRequestFileName;

	private String sourceResponseFileName;

	private String destinationResponseFileName;

	private Boolean manualMapping;

	private String inputFormatType;

	private String isoPortNo;

	private String isoHostName;

	private String isoChannelName;

	private String isoOperationType;

	@CreatedDate
	private Date createdDate;

	@CreatedBy
	private String createdBy;

	@LastModifiedDate
	private Date updatedDate;

	@LastModifiedBy
	private String modifiedBy;

	@JsonProperty("httpMethod")
	private String httpMethod;

	@JsonProperty("httpHeader")
	private String httpHeader;

	@JsonProperty("pathParams")
	private String pathParams;

	@JsonProperty("tokenHeaders")
	private String tokenHeaders;

	@JsonProperty("queryParams")
	private String queryParams;

	@JsonProperty("contentType")
	private String contentType;

	@JsonProperty("contentTypeResponse")
	private String contentTypeResponse;

	@JsonProperty("authScheme")
	private String authScheme;

	@JsonProperty("xmlTokenUserName")
	private String xmlTokenUserName;

	@JsonProperty("xmlTokenPassword")
	private String xmlTokenPassword;

	@JsonProperty("xmlToken")
	private String xmlToken;

	@JsonProperty("serverURL")
	private String serverURL;

	@JsonProperty("prePostSetdata")
	private String prePostSetdata;

	@JsonProperty("drServiceUrl")
	private String drServiceUrl;

	@JsonProperty("drTokenURL")
	private String drTokenURL;

	@JsonProperty("enableDRURL")
	private String enableDRURL;

	@JsonProperty("formUrlEncodedFields")
	private String formUrlEncodedFields;

	@JsonProperty("dbParams")
	private String dbParams;
	
    @JsonProperty("reqMapping")
    private String reqMapping;
    
    @JsonProperty("resMapping")
    private String resMapping;

}