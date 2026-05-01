package com.finscape.commonlib.model;

import java.util.Date;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(indexes =  @Index(
        name = "idx_operation_servicedefinitionid",
        columnList = "servicedefinition_serviceid",
        unique = false
    ))
public class Operation {
	
	@Id
	@Column(name = "id")
	@JsonProperty("operationId")
	private String operationId;
	
	@JsonProperty("apiName")
	private String apiName;
	
	@JsonProperty("query")
	private String query;
	
	@JsonProperty("apiDescription")
	private String apiDescription;
	
	@JsonProperty("name")
	private String name;
	
	@JsonProperty("soapAction")
	private String soapAction;
	
	@JsonProperty("appOperationName")
    @Column(name = "app_operation_name")
	private String appOperationName;
	
    @JsonProperty("servicedefinition_serviceid")
    private String servicedefinition_serviceid;

	@Transient
	@JsonProperty("requestJSONLocation")
	private String requestJSONLocation;

	@Transient
	@JsonProperty("responseJSONLocation")
	private String responseJSONLocation;

	@JsonProperty("requestClass")
	private String requestClass;

	@JsonProperty("responseClass")
	private String responseClass;

	@OneToMany(cascade=CascadeType.ALL, fetch=FetchType.LAZY)
    @JoinColumn(name="operationid")
	@JsonProperty("classMetadata")
	private Set<ClassMetadata> classMetadata = null;
	
	@JsonProperty("json2JsonServiceDefinition")
    @OneToOne(cascade=CascadeType.ALL, fetch=FetchType.LAZY)
    @JoinColumn(name="id")
    private Json2JsonServiceDefinition json2JsonServiceDefinition;
	
	@Transient
	@JsonProperty("emailAdapterEntity")
    private EmailAdapterEntity emailAdapterEntity;
    
	@JsonProperty("jsonToXML")
    @OneToOne(cascade=CascadeType.ALL)
    @JoinColumn(name="id")
	private JsonToXML jsonToXML;

	@JsonProperty("isoMetadata")
    @OneToOne(cascade=CascadeType.ALL, fetch=FetchType.LAZY)
    @JoinColumn(name="id")
	private IsoMapping isoMetadata;
	
	@OneToMany(cascade = CascadeType.ALL, fetch=FetchType.LAZY)
	@JoinColumn(name = "operationId")
	@JsonProperty("orchestrationEntity")
	private Set<OrchestrationEntity> orchestrationEntity;
    
    @JsonProperty("sourceRequestFileName")
    private String sourceRequestFileName;
    
    @JsonProperty("destinationRequestFileName")
    private String destinationRequestFileName;
    
    @JsonProperty("sourceResponseFileName")
    private String sourceResponseFileName;
    
    @JsonProperty("destinationResponseFileName")
    private String destinationResponseFileName;
    
    @JsonProperty("manualMapping")
    @Column(name = "manual_mapping")
	private Boolean manualMapping;

    @CreatedDate
    private Date createdDate;
    
    @CreatedBy
    private String createdBy;
    
    @LastModifiedDate
    private Date updatedDate;

    @LastModifiedBy
    private String modifiedBy;
	
    @Column(name = "input_format_type")
	private String inputFormatType;

	@Transient
	@JsonProperty("httpMethod")
	private String httpMethod;

	@Transient
	@JsonProperty("httpHeader")
	private String httpHeader;

	@Transient
	@JsonProperty("isoPortNo")
	private String isoPortNo;

	@Transient
	@JsonProperty("isoHostName")
	private String isoHostName;

	@Transient
	@JsonProperty("isoChannelName")
	private String isoChannelName;

	@Transient
	@JsonProperty("isoOperationType")
	private String isoOperationType;
	
	@Transient
	@JsonProperty("pathParams")
	private String pathParams;
	
	@Transient
	@JsonProperty("tokenHeaders")
	private String tokenHeaders;

	@Transient
	@JsonProperty("queryParams")
	private String queryParams;

	@Transient
	@JsonProperty("contentType")
	private String contentType;

	@Transient
	@JsonProperty("contentTypeResponse")
	private String contentTypeResponse;

	@Transient
	@JsonProperty("authScheme")
	private String authScheme;

	@Transient
	@JsonProperty("xmlTokenUserName")
    private String xmlTokenUserName;

	@Transient
	@JsonProperty("xmlTokenPassword")
    private String xmlTokenPassword;

	@Transient
	@JsonProperty("xmlToken")
    private String xmlToken;

	@Transient
    @JsonProperty("serverURL")
    private String serverURL;
	
    @JsonProperty("prePostSetdata")
    @Column(length = 1000)
    private String prePostSetdata;
    
	@Transient
    @JsonProperty("drServiceUrl")
    private String drServiceUrl;
    
	@Transient
    @JsonProperty("drTokenURL")
    private String drTokenURL;
    
	@Transient
    @JsonProperty("enableDRURL")
    private String enableDRURL;

	@Transient
	@JsonProperty("formUrlEncodedFields")
	private String formUrlEncodedFields;

	@Transient
    @JsonProperty("dbParams")
    private String dbParams;
	
    @JsonProperty("sourceRequestFileData")
    private String sourceRequestFileData;
    
    @JsonProperty("destinationRequestFileData")
    private String destinationRequestFileData;
    
    @JsonProperty("sourceResponseFileData")
    private String sourceResponseFileData;
    
    @JsonProperty("destinationResponseFileData")
    private String destinationResponseFileData;
	
    @JsonProperty("reqMapping")
    private String reqMapping;
    
    @JsonProperty("resMapping")
    private String resMapping;
    
	@JsonProperty("operationId")
	public String getOperationId() {
		return operationId;
	}
	
	@JsonProperty("operationId")
	public void setOperationId(String operationId) {
		this.operationId = operationId;
	}
	
	@JsonProperty("name")
	public String getName() {
		return name;
	}
	
	@JsonProperty("name")
	public void setName(String name) {
		this.name = name;
	}
	
	@JsonProperty("soapAction")
	public String getSoapAction() {
		return soapAction;
	}
	
	@JsonProperty("soapAction")
	public void setSoapAction(String soapAction) {
		this.soapAction = soapAction;
	}
	
	@JsonProperty("classMetadata")
	public Set<ClassMetadata> getClassMetadata() {
		return classMetadata;
	}
	
	@JsonProperty("classMetadata")
	public void setClassMetadata(Set<ClassMetadata> classMetadata) {
		this.classMetadata = classMetadata;
	}

	@JsonProperty("appOperationName")
	public String getAppOperationName() {
		return appOperationName;
	}
	
	@JsonProperty("appOperationName")
	public void setAppOperationName(String appOperationName) {
		this.appOperationName = appOperationName;
	}

	@JsonProperty("responseJSONLocation")
	public String getResponseJSONLocation() {
		return responseJSONLocation;
	}

	@JsonProperty("responseJSONLocation")
	public void setResponseJSONLocation(String responseJSONLocation) {
		this.responseJSONLocation = responseJSONLocation;
	}

	@JsonProperty("requestJSONLocation")
	public String getRequestJSONLocation() {
		return requestJSONLocation;
	}
	
	@JsonProperty("requestJSONLocation")
	public void setRequestJSONLocation(String requestJSONLocation) {
		this.requestJSONLocation = requestJSONLocation;
	}

	@JsonProperty("requestClass")
	public String getRequestClass() {
		return requestClass;
	}

	@JsonProperty("requestClass")
	public void setRequestClass(String requestClass) {
		this.requestClass = requestClass;
	}
	
	@JsonProperty("responseClass")
	public String getResponseClass() {
		return responseClass;
	}
	
	@JsonProperty("responseClass")
	public void setResponseClass(String responseClass) {
		this.responseClass = responseClass;
	}
	
	public String toString() {
		return this.name;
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

	public Json2JsonServiceDefinition getJson2JsonServiceDefinition() {
		return json2JsonServiceDefinition;
	}

	public void setJson2JsonServiceDefinition(Json2JsonServiceDefinition json2JsonServiceDefinition) {
		this.json2JsonServiceDefinition = json2JsonServiceDefinition;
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

	public String getQuery() {
		return query;
	}

	public void setQuery(String query) {
		this.query = query;
	}

	public String getHttpMethod() {
		return httpMethod;
	}

	public void setHttpMethod(String httpMethod) {
		this.httpMethod = httpMethod;
	}

	public String getHttpHeader() {
		return httpHeader;
	}

	public void setHttpHeader(String httpHeader) {
		this.httpHeader = httpHeader;
	}

	public String getPathParams() {
		return pathParams;
	}

	public void setPathParams(String pathParams) {
		this.pathParams = pathParams;
	}

	public String getContentType() {
		return contentType;
	}

	public void setContentType(String contentType) {
		this.contentType = contentType;
	}

	public String getContentTypeResponse() {
		return contentTypeResponse;
	}

	public void setContentTypeResponse(String contentTypeResponse) {
		this.contentTypeResponse = contentTypeResponse;
	}

	public String getAuthScheme() {
		return authScheme;
	}

	public void setAuthScheme(String authScheme) {
		this.authScheme = authScheme;
	}

	public String getXmlTokenUserName() {
		return xmlTokenUserName;
	}

	public void setXmlTokenUserName(String xmlTokenUserName) {
		this.xmlTokenUserName = xmlTokenUserName;
	}

	public String getXmlTokenPassword() {
		return xmlTokenPassword;
	}

	public void setXmlTokenPassword(String xmlTokenPassword) {
		this.xmlTokenPassword = xmlTokenPassword;
	}

	public String getXmlToken() {
		return xmlToken;
	}

	public void setXmlToken(String xmlToken) {
		this.xmlToken = xmlToken;
	}

	public String getServerURL() {
		return serverURL;
	}

	public void setServerURL(String serverURL) {
		this.serverURL = serverURL;
	}

	public String getTokenHeaders() {
		return tokenHeaders;
	}

	public void setTokenHeaders(String tokenHeaders) {
		this.tokenHeaders = tokenHeaders;
	}

	public String getQueryParams() {
		return queryParams;
	}

	public void setQueryParams(String queryParams) {
		this.queryParams = queryParams;
	}

	public String getServicedefinition_serviceid() {
		return servicedefinition_serviceid;
	}

	public void setServicedefinition_serviceid(String servicedefinition_serviceid) {
		this.servicedefinition_serviceid = servicedefinition_serviceid;
	}

	public String getPrePostSetdata() {
		return prePostSetdata;
	}

	public void setPrePostSetdata(String prePostSetdata) {
		this.prePostSetdata = prePostSetdata;
	}

	public String getDrTokenURL() {
		return drTokenURL;
	}

	public void setDrTokenURL(String drTokenURL) {
		this.drTokenURL = drTokenURL;
	}

	public String getDrServiceUrl() {
		return drServiceUrl;
	}

	public void setDrServiceUrl(String drServiceUrl) {
		this.drServiceUrl = drServiceUrl;
	}

	public Set<OrchestrationEntity> getOrchestrationEntity() {
		return orchestrationEntity;
	}

	public void setOrchestrationEntity(Set<OrchestrationEntity> orchestrationEntity) {
		this.orchestrationEntity = orchestrationEntity;
	}

	public String getFormUrlEncodedFields() {
		return formUrlEncodedFields;
	}

	public void setFormUrlEncodedFields(String formUrlEncodedFields) {
		this.formUrlEncodedFields = formUrlEncodedFields;
	}

	public String getEnableDRURL() {
		return enableDRURL;
	}

	public void setEnableDRURL(String enableDRURL) {
		this.enableDRURL = enableDRURL;
	}

	public String getDbParams() {
		return dbParams;
	}

	public void setDbParams(String dbParams) {
		this.dbParams = dbParams;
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

	public String getSourceRequestFileName() {
		return sourceRequestFileName;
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

	public Boolean getManualMapping() {
		return manualMapping;
	}

	public void setManualMapping(Boolean manualMapping) {
		this.manualMapping = manualMapping;
	}

	public String getInputFormatType() {
		return inputFormatType;
	}

	public void setInputFormatType(String inputFormatType) {
		this.inputFormatType = inputFormatType;
	}

	public JsonToXML getJsonToXML() {
		return jsonToXML;
	}

	public void setJsonToXML(JsonToXML jsonToXML) {
		this.jsonToXML = jsonToXML;
	}

    @JsonProperty("isoMetadata")
	public IsoMapping getIsoMetadata() {
		return isoMetadata;
	}

    @JsonProperty("isoMetadata")
	public void setIsoMetadata(IsoMapping isoMetadata) {
		this.isoMetadata = isoMetadata;
	}

	public String getIsoOperationType() {
		return isoOperationType;
	}

	public void setIsoOperationType(String isoOperationType) {
		this.isoOperationType = isoOperationType;
	}

	public String getIsoPortNo() {
		return isoPortNo;
	}

	public void setIsoPortNo(String isoPortNo) {
		this.isoPortNo = isoPortNo;
	}

	public String getIsoHostName() {
		return isoHostName;
	}

	public void setIsoHostName(String isoHostName) {
		this.isoHostName = isoHostName;
	}

	public String getIsoChannelName() {
		return isoChannelName;
	}

	public void setIsoChannelName(String isoChannelName) {
		this.isoChannelName = isoChannelName;
	}

	public EmailAdapterEntity getEmailAdapterEntity() {
		return emailAdapterEntity;
	}

	public void setEmailAdapterEntity(EmailAdapterEntity emailAdapterEntity) {
		this.emailAdapterEntity = emailAdapterEntity;
	}

	public String getSourceRequestFileData() {
		return sourceRequestFileData;
	}

	public void setSourceRequestFileData(String sourceRequestFileData) {
		this.sourceRequestFileData = sourceRequestFileData;
	}

	public String getDestinationRequestFileData() {
		return destinationRequestFileData;
	}

	public void setDestinationRequestFileData(String destinationRequestFileData) {
		this.destinationRequestFileData = destinationRequestFileData;
	}

	public String getSourceResponseFileData() {
		return sourceResponseFileData;
	}

	public void setSourceResponseFileData(String sourceResponseFileData) {
		this.sourceResponseFileData = sourceResponseFileData;
	}

	public String getDestinationResponseFileData() {
		return destinationResponseFileData;
	}

	public void setDestinationResponseFileData(String destinationResponseFileData) {
		this.destinationResponseFileData = destinationResponseFileData;
	}

	public String getReqMapping() {
		return reqMapping;
	}

	public void setReqMapping(String reqMapping) {
		this.reqMapping = reqMapping;
	}

	public String getResMapping() {
		return resMapping;
	}

	public void setResMapping(String resMapping) {
		this.resMapping = resMapping;
	}


}