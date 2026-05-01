package com.finscape.commonlib.model;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "servicedefinition", uniqueConstraints=
@UniqueConstraint(columnNames={"name", "version"}))
public class ServiceDefinition {

	@Id
    @Column(name = "id")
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
    
    @Column(length = 80000)
    @JsonProperty("operations")
    @OneToMany(cascade=CascadeType.ALL)
    @OrderBy(value="name ASC")
    @JoinColumn(name="servicedefinition_serviceid")
    private Set<Operation> operations;
    
    @OneToOne(cascade=CascadeType.ALL, fetch=FetchType.LAZY)
    @JoinColumn(name="id")
    private DatabaseDetails databaseDetails;

    @JsonProperty("applicationServiceName")
    private String applicationServiceName;
    
    @JsonProperty("requestHeaderClass")
    private String requestHeaderClass;

    @JsonProperty("responseHeaderClass")
    private String responseHeaderClass;

    @JsonProperty("drStatus")
    @Column(name = "dr_status")
    private String drStatus;
    
    @JsonIgnore
    @Transient
    private Map<String, Object> additionalProperties = new HashMap<String, Object>();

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
	@Column(name = "backend_system")
    private SystemType backendSystem;
    
    @JsonProperty("enrichmentEnabled")
    private boolean enrichmentEnabled;

    @Transient
    @JsonProperty("dataSourceName")
    private String dataSourceName;
    
    @Transient
    @JsonProperty("dbDriverName")
    private String dbDriverName;
    
    @Transient
    @JsonProperty("dbPassword")
    private String dbPassword;
    
    @Transient
    @JsonProperty("dbType")
    private String dbType;
    
    @Transient
    @JsonProperty("dbURL")
    private String dbURL;
    
    @Transient
    @JsonProperty("dbUserName")
    private String dbUserName;
    
    @JsonProperty("name")
    public String getName() {
        return name;
    }

    @JsonProperty("name")
    public void setName(String name) {
        this.name = name;
    }

    @JsonProperty("description")
    public String getDescription() {
        return description;
    }

    @JsonProperty("description")
    public void setDescription(String description) {
        this.description = description;
    }

    @JsonProperty("packageName")
    public String getPackageName() {
        return packageName;
    }

    @JsonProperty("packageName")
    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    @JsonProperty("schemaLocation")
    public String getSchemaLocation() {
        return schemaLocation;
    }

    @JsonProperty("schemaLocation")
    public void setSchemaLocation(String schemaLocation) {
        this.schemaLocation = schemaLocation;
    }

    @JsonProperty("version")
    public Double getVersion() {
        return version;
    }

    @JsonProperty("version")
    public void setVersion(Double version) {
        this.version = version;
    }

    @JsonProperty("endpointURL")
    public String getEndpointURL() {
        return endpointURL;
    }

    @JsonProperty("endpointURL")
    public void setEndpointURL(String endpointURL) {
        this.endpointURL = endpointURL;
    }

    @JsonProperty("classes")
    public String getClasses() {
        return classes;
    }

    @JsonProperty("classes")
    public void setClasses(String classes) {
        this.classes = classes;
    }

    @JsonProperty("operations")
    public Set<Operation> getOperations() {
        return operations;
    }

    @JsonProperty("operations")
    public void setOperations(Set<Operation> operations) {
        this.operations = operations;
    }

    @JsonAnyGetter
    public Map<String, Object> getAdditionalProperties() {
        return this.additionalProperties;
    }

    @JsonAnySetter
    public void setAdditionalProperty(String name, Object value) {
        this.additionalProperties.put(name, value);
    }

    @JsonProperty("serviceID")
	public String getServiceID() {
		return serviceID;
	}

    @JsonProperty("serviceID")
    public void setServiceID(String serviceID) {
		this.serviceID = serviceID;
	}

    @JsonProperty("serviceType")
	public ServiceType getServiceType() {
		return serviceType;
	}

    @JsonProperty("serviceType")
	public void setServiceType(ServiceType serviceType) {
		this.serviceType = serviceType;
	}

	@JsonProperty("soapVersion")
	public String getSoapVersion() {
		return soapVersion;
	}
	
	@JsonProperty("soapVersion")
	public void setSoapVersion(String soapVersion) {
		this.soapVersion = soapVersion;
	}
	
	@JsonProperty("requestJSONclasses")
    public String getRequestJSONclasses() {
		return requestJSONclasses;
	}

	@JsonProperty("requestJSONclasses")
	public void setRequestJSONclasses(String requestJSONclasses) {
		this.requestJSONclasses = requestJSONclasses;
	}

	@JsonProperty("responseJSONclasses")
	public String getResponseJSONclasses() {
		return responseJSONclasses;
	}

	@JsonProperty("responseJSONclasses")
	public void setResponseJSONclasses(String responseJSONclasses) {
		this.responseJSONclasses = responseJSONclasses;
	}

	@JsonProperty("applicationServiceName")
	public String getApplicationServiceName() {
		return applicationServiceName;
	}

	@JsonProperty("applicationServiceName")
	public void setApplicationServiceName(String applicationServiceName) {
		this.applicationServiceName = applicationServiceName;
	}

	@JsonProperty("requestHeaderClass")
	public String getRequestHeaderClass() {
		return requestHeaderClass;
	}

	@JsonProperty("requestHeaderClass")
	public void setRequestHeaderClass(String requestHeaderClass) {
		this.requestHeaderClass = requestHeaderClass;
	}
	
	@JsonProperty("responseHeaderClass")
	public String getResponseHeaderClass() {
		return responseHeaderClass;
	}

	@JsonProperty("responseHeaderClass")
	public void setResponseHeaderClass(String responseHeaderClass) {
		this.responseHeaderClass = responseHeaderClass;
	}

	@JsonProperty("backendSystem")
	public SystemType getBackendSystem() {
		return backendSystem;
	}
	
	@JsonProperty("backendSystem")
	public void setBackendSystem(SystemType backendSystem) {
		this.backendSystem = backendSystem;
	}

	@JsonProperty("wsdlLocation")
	public String getWsdlLocation() {
		return wsdlLocation;
	}

	@JsonProperty("wsdlLocation")
	public void setWsdlLocation(String wsdlLocation) {
		this.wsdlLocation = wsdlLocation;
	}

	public Date getCreatedDate() {
		return createdDate;
	}

	public void setCreatedDate(Date createdDate) {
		this.createdDate = createdDate;
	}

	public Date getUpdatedDate() {
		return updatedDate;
	}

	public void setUpdatedDate(Date updatedDate) {
		this.updatedDate = updatedDate;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public String getModifiedBy() {
		return modifiedBy;
	}

	public void setModifiedBy(String modifiedBy) {
		this.modifiedBy = modifiedBy;
	}

    @JsonProperty("status")
    public StatusType getStatus() {
        return status;
    }

    @JsonProperty("status")
    public void setStatus(StatusType status) {
        this.status = status;
    }

    @JsonProperty("enrichmentEnabled")
	public boolean isEnrichmentEnabled() {
		return enrichmentEnabled;
	}

    @JsonProperty("enrichmentEnabled")
	public void setEnrichmentEnabled(boolean enrichmentEnabled) {
		this.enrichmentEnabled = enrichmentEnabled;
	}

	public void setAdditionalProperties(Map<String, Object> additionalProperties) {
		this.additionalProperties = additionalProperties;
	}
	
    @JsonProperty("category")
	public String getCategory() {
		return category;
	}

	@JsonProperty("category")
	public void setCategory(String category) {
		this.category = category;
	}

    @JsonProperty("module")
	public String getModule() {
		return module;
	}

	@JsonProperty("module")
	public void setModule(String module) {
		this.module = module;
	}

	@JsonProperty("dataSourceName")
	public String getDataSourceName() {
		return dataSourceName;
	}

	@JsonProperty("dataSourceName")
	public void setDataSourceName(String dataSourceName) {
		this.dataSourceName = dataSourceName;
	}

	@JsonProperty("dbDriverName")
	public String getDbDriverName() {
		return dbDriverName;
	}

	@JsonProperty("dbDriverName")
	public void setDbDriverName(String dbDriverName) {
		this.dbDriverName = dbDriverName;
	}

	@JsonProperty("dbPassword")
	public String getDbPassword() {
		return dbPassword;
	}

	@JsonProperty("dbPassword")
	public void setDbPassword(String dbPassword) {
		this.dbPassword = dbPassword;
	}

	@JsonProperty("dbType")
	public String getDbType() {
		return dbType;
	}

	@JsonProperty("dbType")
	public void setDbType(String dbType) {
		this.dbType = dbType;
	}

	@JsonProperty("dbURL")
	public String getDbURL() {
		return dbURL;
	}

	@JsonProperty("dbURL")
	public void setDbURL(String dbURL) {
		this.dbURL = dbURL;
	}

	@JsonProperty("dbUserName")
	public String getDbUserName() {
		return dbUserName;
	}

	@JsonProperty("dbUserName")
	public void setDbUserName(String dbUserName) {
		this.dbUserName = dbUserName;
	}

	public String getDrStatus() {
		return drStatus;
	}

	public void setDrStatus(String drStatus) {
		this.drStatus = drStatus;
	}

	public DatabaseDetails getDatabaseDetails() {
		return databaseDetails;
	}

	public void setDatabaseDetails(DatabaseDetails databaseDetails) {
		this.databaseDetails = databaseDetails;
	}
    
}