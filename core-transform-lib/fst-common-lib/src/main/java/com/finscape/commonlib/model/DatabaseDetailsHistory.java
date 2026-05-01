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
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "database_adapter_history")
@Data
public class DatabaseDetailsHistory {
	
	@Id
	@GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "db_details_his_sequence")
	@SequenceGenerator(name = "db_details_his_sequence", sequenceName = "DB_DETAILS_HIS_SEQ", allocationSize = 1)
	@Column(name = "db_seqid")
	private long dbSeqid;
	
	@Column(name = "id")
    private String id;

    @JsonProperty("service_id")
    private String serviceId;

    @JsonProperty("dbUrl")
    private String databaseUrl;

    @JsonProperty("dbUserName")
    private String databaseUserName;

    @JsonProperty("dbPassword")
    private String dbPassword;

    @JsonProperty("dbDriverName")
    private String databaseDriverName;

    @JsonProperty("dbType")
    private String databaseType;

    @CreatedBy
    private String createdBy;
    
    @LastModifiedDate
    private Date updatedDate;

    @LastModifiedBy
    private String modifiedBy;

}
