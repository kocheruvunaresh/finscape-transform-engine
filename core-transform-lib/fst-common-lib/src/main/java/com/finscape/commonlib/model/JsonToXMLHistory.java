package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
@Entity
@Table(name ="jsontoxml_history")
public class JsonToXMLHistory {
	
	
	@Id
	@GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "jsonToXml_his_sequence")
	@SequenceGenerator(name = "jsonToXml_his_sequence", sequenceName = "JSONTOXML_HIS_SEQ", allocationSize = 1)
	@Column(name = "seqid")
	private long seqid;
	
	
    @Column(name = "id")
    @JsonProperty("id")
    private String id;
    
    @JsonProperty("operationID")
    private String operationID;

    @JsonProperty("serviceID")
    private String serviceID;

    @JsonProperty("httpMethod")
    private String httpMethod;

    @JsonProperty("httpHeader")
    private String httpHeader;

    @JsonProperty("pathParams")
    private String pathParams;
    
    @JsonProperty("queryParams")
    private String queryParams;

    @JsonProperty("tokenHeaders")
    private String tokenHeaders;

    @JsonProperty("contentType")
    private String contentType;

    @JsonProperty("contentTypeRespponse")
    private String contentTypeRespponse;

    @JsonProperty("authenticationScheme")
    private String authenticationScheme;

    @JsonProperty("userId")
    private String userId;

    @JsonProperty("password")
    private String password;

    @JsonProperty("token")
    private String token;

    @JsonProperty("serviceUrl")
    private String serviceUrl;
    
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
    
    @JsonProperty("prePostSetdata")
	@Column(length = 1500)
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
