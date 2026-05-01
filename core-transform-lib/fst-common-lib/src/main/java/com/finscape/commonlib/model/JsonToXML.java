package com.finscape.commonlib.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Date;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "json_to_xml")
public class JsonToXML {

    @Id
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

	@JsonProperty("formUrlEncodedFields")
	private String formUrlEncodedFields;
}
