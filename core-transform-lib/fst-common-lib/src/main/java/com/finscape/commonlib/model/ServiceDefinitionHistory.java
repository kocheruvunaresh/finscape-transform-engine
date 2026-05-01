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

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
@Entity
@Table(name = "servicedefinition_history")
public class ServiceDefinitionHistory {

	@Id
	@GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "service_def_his_sequence")
	@SequenceGenerator(name = "service_def_his_sequence", sequenceName = "SERVICE_DEF_HIS_SEQ", allocationSize = 1)
	@Column(name = "id")
	private long historyId;

    @JsonProperty("serviceID")
    private String serviceID;
    
	@JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;
    
    @JsonProperty("packageName")
    private String packageName;
    
    @JsonProperty("schemaLocation")
    private String schemaLocation;

    @JsonProperty("wsdlLocation")
    private String wsdlLocation;

    @JsonProperty("version")
    private Double version;
    
    @JsonProperty("endpointURL")
    private String endpointURL;
    
    @JsonProperty("requestJSONclasses")
    @Column(length = 30000)
    private String requestJSONclasses = null;
    
    @JsonProperty("category")
    private String category;

    @JsonProperty("module")
    private String module;

    @JsonProperty("responseJSONclasses")
    @Column(length = 30000)
    private String responseJSONclasses = null;
    
    @JsonProperty("classes")
    @Column(length = 200000)
    private String classes = null;
    
    @JsonProperty("applicationServiceName")
    private String applicationServiceName;
    
    @JsonProperty("requestHeaderClass")
    private String requestHeaderClass;

    @JsonProperty("responseHeaderClass")
    private String responseHeaderClass;

    @JsonProperty("drStatus")
    private String drStatus;
    
    @JsonProperty("soapVersion")
    private String soapVersion;
    
    @JsonProperty("status")
    @Enumerated(EnumType.ORDINAL)
    @Column(columnDefinition = "integer default 0")
    private StatusType status = StatusType.ACTIVE;

    @CreatedDate
    private Date createdDate;
    
    @CreatedBy
    private String createdBy;
    
    @LastModifiedDate
    private Date updatedDate;

    @LastModifiedBy
    private String modifiedBy;

    @Column(name = "type")
    @JsonProperty("serviceType")
    @Enumerated(EnumType.STRING)
    private ServiceType serviceType;

    @JsonProperty("backendSystem")
    @Enumerated(EnumType.STRING)
    private SystemType backendSystem;
    
    @JsonProperty("enrichmentEnabled")
    private boolean enrichmentEnabled;

}
