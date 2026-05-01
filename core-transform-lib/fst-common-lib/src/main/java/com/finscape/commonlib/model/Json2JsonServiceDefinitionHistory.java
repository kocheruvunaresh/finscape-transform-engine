package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@Data
@Table(name = "json2json_service_def_history")
public class Json2JsonServiceDefinitionHistory {
	
	@Id
	@GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "jsontojson_his_sequence")
	@SequenceGenerator(name = "jsontojson_his_sequence", sequenceName = "JSONTOJSON_HIS_SEQ", allocationSize = 1)
	@Column(name = "seqjtjid")
	private long seqjtjid;

	@Column(name = "id")
	@JsonProperty("id")
	private String id;

	@JsonProperty("serviceId")
	private String serviceId;

	@JsonProperty("operationId")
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
	private String contentType;

	@JsonProperty("requestUrl")
	private String requestUrl;

	@JsonProperty("tokenUrl")
	private String tokenUrl;

	@JsonProperty("oauthToken")
	private String oauthToken;

	@JsonProperty("httpMethod")
	@Enumerated(EnumType.STRING)
	private HTTPMethod httpMethod;

	@JsonProperty("status")
	@Enumerated(EnumType.ORDINAL)
	@Column(columnDefinition = "integer default 0")
	private StatusType status = StatusType.ACTIVE;

	@JsonProperty("authorizationType")
	private String authorizationType;

	@JsonProperty("requestBody")
	@Column(length = 1000)
	private String requestBody;

	@JsonProperty("queryParams")
	@Column(length = 1000)
	private String queryParams;

	@JsonProperty("pathParams")
	@Column(length = 1000)
	private String pathParams;

	@JsonProperty("tokenHeaders")
	@Column(length = 1000)
	private String tokenHeaders;

	@JsonProperty("requestHeaders")
	@Column(length = 1000)
	private String requestHeaders;

	@JsonProperty("formUrlEncodedFields")
	@Column(length = 1000)
	private String formUrlEncodedFields;

	@JsonProperty("userName")
	private String userName;

	@JsonProperty("password")
	private String password;

	@JsonProperty("version")
	private Double version;

	@JsonProperty("sourceRequestFileName")
	private String sourceRequestFileName;

	@JsonProperty("destinationRequestFileName")
	private String destinationRequestFileName;

	@JsonProperty("sourceResponseFileName")
	private String sourceResponseFileName;

	@JsonProperty("destinationResponseFileName")
	private String destinationResponseFileName;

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

	@JsonProperty("operationMode")
	private String operationMode;

	@JsonProperty("prePostSetdata")
	@Column(length = 1000)
	private String prePostSetdata;

	@JsonProperty("drServiceUrl")
	private String drServiceUrl;

	@JsonProperty("drTokenURL")
	private String drTokenURL;

	@JsonProperty("enableDRURL")
	private String enableDRURL;

	@JsonProperty("dbParams")
	private String dbParams;

	@CreatedDate
	private Date createdDate;

	@CreatedBy
	private String createdBy;

	@LastModifiedDate
	private Date updatedDate;

	@LastModifiedBy
	private String modifiedBy;

}
