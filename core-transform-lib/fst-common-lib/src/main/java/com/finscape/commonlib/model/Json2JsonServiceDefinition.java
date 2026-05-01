/**
 * 
 */
package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * @author Naresh
 *
 */

@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "json2json_service_definition")
public class Json2JsonServiceDefinition {

	@Id
	@Column(name = "id")
	@JsonProperty("id")
	private String id;

	@JsonProperty("serviceId")
	@Column(name = "service_id")
	private String serviceId;

	@JsonProperty("operationId")
	@Column(name = "operation_id")
	private String operationId;

	@JsonProperty("name")
	private String name;

	@JsonProperty("description")
	private String description;

	@JsonProperty("providerCallbackUrl")
	private String providerCallbackUrl;

	@JsonProperty("targetEnvironment")
	private String targerEnvironment;

	@JsonProperty("contentType")
	@Column(name="content_type")
	private String contentType;

	@JsonProperty("contentTypeResp")
	@Column(name="content_type_resp")
	private String contentTypeResp;

	@JsonProperty("requestUrl")
	@Column(name = "request_url")
	private String requestUrl;
	
	@JsonProperty("tokenUrl")
	@Column(name = "token_url")
    private String tokenUrl;
	
	@JsonProperty("oauthToken")
	@Column(name = "oauth_token")
    private String oauthToken;

	@JsonProperty("httpMethod")
	@Enumerated(EnumType.STRING)
	@Column(name = "http_method")
	private HTTPMethod httpMethod;

	@JsonProperty("status")
	@Enumerated(EnumType.ORDINAL)
	@Column(columnDefinition = "integer default 0")
	private StatusType status = StatusType.ACTIVE;

	@JsonProperty("authorizationType")
	@Column(name = "authorization_type")
	private String authorizationType;

	@JsonProperty("requestBody")
	@Column(name = "request_body", length = 1000)
	private String requestBody;

	@JsonProperty("queryParams")
	@Column(name = "query_params", length = 1000)
	private String queryParams;
	
	@JsonProperty("pathParams")
	@Column(name = "path_params", length = 1000)
	private String pathParams;

	@JsonProperty("tokenHeaders")
	@Column(name = "token_headers", length = 1000)
	private String tokenHeaders;
	
	@JsonProperty("requestHeaders")
	@Column(name = "request_headers", length = 1000)
	private String requestHeaders;
	
	@JsonProperty("formUrlEncodedFields")
	@Column(name = "form_url_encoded_fields", length = 1000)
	private String formUrlEncodedFields;
	
	@JsonProperty("userName")
	@Column(name = "user_name")
	private String userName;
	
	@JsonProperty("password")
	private String password;
	
	@JsonProperty("version")
	private Double version;

	@Transient
	@JsonProperty("apiName")
	private String apiName;

	@Transient
	@JsonProperty("apiDescription")
	private String apiDescription;
	
	@JsonProperty("sourceRequestFileName")
    private String sourceRequestFileName;
    
    @JsonProperty("destinationRequestFileName")
	@Column(name = "destination_request_file_name")
    private String destinationRequestFileName;
    
    @JsonProperty("sourceResponseFileName")
	@Column(name = "source_response_file_name")
    private String sourceResponseFileName;
    
    @JsonProperty("destinationResponseFileName")
	@Column(name = "destination_response_file_name")
    private String destinationResponseFileName;
    
    @JsonProperty("sourceRequestFileData")
	@Column(name = "source_request_file_data")
    private String sourceRequestFileData;
    
    @JsonProperty("destinationRequestFileData")
	@Column(name = "destination_request_file_data")
    private String destinationRequestFileData;
    
    @JsonProperty("sourceResponseFileData")
	@Column(name = "source_response_file_data")
    private String sourceResponseFileData;
    
    @JsonProperty("destinationResponseFileData")
	@Column(name = "destination_response_file_data")
    private String destinationResponseFileData;
    
    @JsonProperty("reqMapping")
	@Column(name = "req_mapping")
    private String reqMapping;
    
    @JsonProperty("resMapping")
	@Column(name = "res_mapping")
    private String resMapping;

    @JsonProperty("operationMode")
    private String operationMode;
    
    @JsonProperty("prePostSetdata")
	@Column(name="pre_post_setdata",length = 1000)
    private String prePostSetdata;
	
    @JsonProperty("drServiceUrl")
	@Column(name="dr_service_url")
    private String drServiceUrl;
    
    @JsonProperty("drTokenURL")
	@Column(name="dr_tokenurl")
    private String drTokenURL;
    
    @JsonProperty("enableDRURL")
	@Column(name="enabledrurl")
    private String enableDRURL;
    
    @JsonProperty("dbParams")
	@Column(name="db_params")
    private String dbParams;
    
    @Transient
	@JsonProperty("requestId")
	private String requestId;
    
    @Transient
	@JsonProperty("userId")
	private Integer userId;
    
    @Transient
    private boolean manualMapping;
    
	@CreatedDate
	private Date createdDate;

	@CreatedBy
	private String createdBy;

	@LastModifiedDate
	private Date updatedDate;

	@LastModifiedBy
	private String modifiedBy;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getServiceId() {
		return serviceId;
	}

	public void setServiceId(String serviceId) {
		this.serviceId = serviceId;
	}

	public String getOperationId() {
		return operationId;
	}

	public void setOperationId(String operationId) {
		this.operationId = operationId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getProviderCallbackUrl() {
		return providerCallbackUrl;
	}

	public void setProviderCallbackUrl(String providerCallbackUrl) {
		this.providerCallbackUrl = providerCallbackUrl;
	}

	public String getTargerEnvironment() {
		return targerEnvironment;
	}

	public void setTargerEnvironment(String targerEnvironment) {
		this.targerEnvironment = targerEnvironment;
	}

	public String getContentType() {
		return contentType;
	}

	public void setContentType(String contentType) {
		this.contentType = contentType;
	}

	public String getRequestUrl() {
		return requestUrl;
	}

	public void setRequestUrl(String requestUrl) {
		this.requestUrl = requestUrl;
	}

	public String getTokenUrl() {
		return tokenUrl;
	}

	public void setTokenUrl(String tokenUrl) {
		this.tokenUrl = tokenUrl;
	}

	public HTTPMethod getHttpMethod() {
		return httpMethod;
	}

	public void setHttpMethod(HTTPMethod httpMethod) {
		this.httpMethod = httpMethod;
	}

	public StatusType getStatus() {
		return status;
	}

	public void setStatus(StatusType status) {
		this.status = status;
	}

	public String getAuthorizationType() {
		return authorizationType;
	}

	public void setAuthorizationType(String authorizationType) {
		this.authorizationType = authorizationType;
	}

	public String getRequestBody() {
		return requestBody;
	}

	public void setRequestBody(String requestBody) {
		this.requestBody = requestBody;
	}

	public String getQueryParams() {
		return queryParams;
	}

	public void setQueryParams(String queryParams) {
		this.queryParams = queryParams;
	}

	public String getTokenHeaders() {
		return tokenHeaders;
	}

	public void setTokenHeaders(String tokenHeaders) {
		this.tokenHeaders = tokenHeaders;
	}

	public String getRequestHeaders() {
		return requestHeaders;
	}

	public void setRequestHeaders(String requestHeaders) {
		this.requestHeaders = requestHeaders;
	}

	public Integer getUserId() {
		return userId;
	}

	public void setUserId(Integer userId) {
		this.userId = userId;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public Double getVersion() {
		return version;
	}

	public void setVersion(Double version) {
		this.version = version;
	}

	public Date getCreatedDate() {
		return createdDate;
	}

	public void setCreatedDate(Date createdDate) {
		this.createdDate = createdDate;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public Date getUpdatedDate() {
		return updatedDate;
	}

	public void setUpdatedDate(Date updatedDate) {
		this.updatedDate = updatedDate;
	}

	public String getModifiedBy() {
		return modifiedBy;
	}

	public void setModifiedBy(String modifiedBy) {
		this.modifiedBy = modifiedBy;
	}

	public String getPathParams() {
		return pathParams;
	}

	public void setPathParams(String pathParams) {
		this.pathParams = pathParams;
	}

	public String getApiName() {
		return apiName;
	}

	public void setApiName(String apiName) {
		this.apiName = apiName;
	}

	public String getApiDescription() {
		return apiDescription;
	}

	public void setApiDescription(String apiDescription) {
		this.apiDescription = apiDescription;
	}

	public String getSourceRequestFileName() {
		return sourceRequestFileName;
	}

	public String getRequestId() {
		return requestId;
	}

	public void setRequestId(String requestId) {
		this.requestId = requestId;
	}

	public void setSourceRequestFileName(String sourceRequestFileName) {
		this.sourceRequestFileName = sourceRequestFileName;
	}

	public String getDestinationRequestFileName() {
		return destinationRequestFileName;
	}

	public void setDestinationRequestFileName(String destinationRequestFileName) {
		this.destinationRequestFileName = destinationRequestFileName;
	}

	public String getSourceResponseFileName() {
		return sourceResponseFileName;
	}

	public void setSourceResponseFileName(String sourceResponseFileName) {
		this.sourceResponseFileName = sourceResponseFileName;
	}

	public String getDestinationResponseFileName() {
		return destinationResponseFileName;
	}

	public void setDestinationResponseFileName(String destinationResponseFileName) {
		this.destinationResponseFileName = destinationResponseFileName;
	}

	public String getOauthToken() {
		return oauthToken;
	}

	public void setOauthToken(String oauthToken) {
		this.oauthToken = oauthToken;
	}

	public String getOperationMode() {
		return operationMode;
	}

	public void setOperationMode(String operationMode) {
		this.operationMode = operationMode;
	}

	public String getPrePostSetdata() {
		return prePostSetdata;
	}

	public void setPrePostSetdata(String prePostSetdata) {
		this.prePostSetdata = prePostSetdata;
	}

	public String getDrServiceUrl() {
		return drServiceUrl;
	}

	public void setDrServiceUrl(String drServiceUrl) {
		this.drServiceUrl = drServiceUrl;
	}

	public String getDrTokenURL() {
		return drTokenURL;
	}

	public void setDrTokenURL(String drTokenURL) {
		this.drTokenURL = drTokenURL;
	}

	public String getEnableDRURL() {
		return enableDRURL;
	}

	public void setEnableDRURL(String enableDRURL) {
		this.enableDRURL = enableDRURL;
	}

	public String getFormUrlEncodedFields() {
		return formUrlEncodedFields;
	}

	public void setFormUrlEncodedFields(String formUrlEncodedFields) {
		this.formUrlEncodedFields = formUrlEncodedFields;
	}

	public String getDbParams() {
		return dbParams;
	}

	public void setDbParams(String dbParams) {
		this.dbParams = dbParams;
	}

	public String getSourceRequestFileData() {
		return sourceRequestFileData;
	}

	public String getDestinationRequestFileData() {
		return destinationRequestFileData;
	}

	public String getSourceResponseFileData() {
		return sourceResponseFileData;
	}

	public String getDestinationResponseFileData() {
		return destinationResponseFileData;
	}

	public void setSourceRequestFileData(String sourceRequestFileData) {
		this.sourceRequestFileData = sourceRequestFileData;
	}

	public void setDestinationRequestFileData(String destinationRequestFileData) {
		this.destinationRequestFileData = destinationRequestFileData;
	}

	public void setSourceResponseFileData(String sourceResponseFileData) {
		this.sourceResponseFileData = sourceResponseFileData;
	}

	public void setDestinationResponseFileData(String destinationResponseFileData) {
		this.destinationResponseFileData = destinationResponseFileData;
	}

	public String getReqMapping() {
		return reqMapping;
	}

	public String getResMapping() {
		return resMapping;
	}

	public void setReqMapping(String reqMapping) {
		this.reqMapping = reqMapping;
	}

	public void setResMapping(String resMapping) {
		this.resMapping = resMapping;
	}

	public boolean getManualMapping() {
		return manualMapping;
	}

	public void setManualMapping(boolean manualMapping) {
		this.manualMapping = manualMapping;
	}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String userName) {
		this.userName = userName;
	}

	public String getContentTypeResp() {
		return contentTypeResp;
	}

	public void setContentTypeResp(String contentTypeResp) {
		this.contentTypeResp = contentTypeResp;
	}

}
