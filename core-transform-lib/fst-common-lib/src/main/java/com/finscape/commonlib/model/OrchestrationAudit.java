package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Entity
@Table(name = "ORCHESTRATION_AUDIT")
@EntityListeners(AuditingEntityListener.class)
@Data
@Setter
@Getter
@ToString
public class OrchestrationAudit {

	@Id
	@Column(name = "id")
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "audit_id1_sequence")
	@SequenceGenerator(name = "audit_id1_sequence", sequenceName = "SEQ_ORCHESTRATION_AUDIT", allocationSize = 1)
	private Long id;

	@Column(name = "orch_request", length = 3000)
	private String orchestrationRequest;

	@Column(name = "orch_response", length = 3000)
	private String orchestrationResponse;

	@Column(name = "orch_stts", length = 3000)
	private int orchestrationStatus;
	
	@Column(name = "api_1_req", length = 3000)
	private String orchestrationAPI1Request;

	@Column(name = "api_1_resp", length = 3000)
	private String orchestrationAPI1Response;

	@Column(name = "api_1_stts")
	private int orchestrationAPI1Status;

	@Column(name = "api_1_process_stts")
	private String orchestrationAPI1ProcessStatus;
	
	@Column(name = "api_2_req", length = 3000)
	private String orchestrationAPI2Request;

	@Column(name = "api_2_resp", length = 3000)
	private String orchestrationAPI2Response;

	@Column(name = "api_2_stts")
	private int orchestrationAPI2Status;

	@Column(name = "api_2_process_stts")
	private String orchestrationAPI2ProcessStatus;
	
	@Column(name = "api_3_req", length = 3000)
	private String orchestrationAPI3Request;

	@Column(name = "api_3_resp", length = 3000)
	private String orchestrationAPI3Response;

	@Column(name = "api_3_stts")
	private int orchestrationAPI3Status;

	@Column(name = "api_3_process_stts")
	private String orchestrationAPI3ProcessStatus;
	
	@Column(name = "api_4_req", length = 3000)
	private String orchestrationAPI4Request;

	@Column(name = "api_4_resp", length = 3000)
	private String orchestrationAPI4Response;

	@Column(name = "api_4_stts")
	private int orchestrationAPI4Status;

	@Column(name = "api_4_process_stts")
	private String orchestrationAPI4ProcessStatus;
	
	@Column(name = "api_5_req", length = 3000)
	private String orchestrationAPI5Request;

	@Column(name = "api_5_resp", length = 3000)
	private String orchestrationAPI5Response;

	@Column(name = "api_5_stts")
	private int orchestrationAPI5Status;

	@Column(name = "api_5_process_stts")
	private String orchestrationAPI5ProcessStatus;

	@CreatedDate
	private Date createdDate;

	@CreatedBy
	private String createdBy;
}
