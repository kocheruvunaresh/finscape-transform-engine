package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

/**
 * @author Naresh
 *
 */

@Entity
@Data
@Table(name = "biller_dtls_his")
@IdClass(BillerIdVersionCmpKey.class)
public class BillerHistoryEntity {

	@Id
	@Column(name = "biller_id")
	private Long id;

	@JsonProperty("billerName")
	@Column(name = "biller_name")
	private String billerName;

	@JsonProperty("billerDesc")
	@Column(name = "biller_desc")
	private String billerDesc;

	@JsonProperty("transferType")
	@Column(name = "transfer_type")
	private String transferType;

	@JsonProperty("billerMoreDetails")
	@Column(name = "biller_more_details")
	private String billerMoreDetails;

	@JsonProperty("validationOperationId")
	@Column(name = "validation_operation_id")
	private String validationOperationId;

	@JsonProperty("validationServiceId")
	@Column(name = "validation_service_id")
	private String validationServiceId;

	@JsonProperty("notificationServiceId")
	@Column(name = "notification_service_id")
	private String notificationServiceId;

	@JsonProperty("notificationOperationId")
	@Column(name = "notification_operation_id")
	private String notificationOperationId;

	@JsonProperty("notificationRequiredFlag")
	@Column(name = "notification_required_flag")
	private String notificationRequiredFlag;
	
	@JsonProperty("enableNotifications")
	@Column(name = "enable_notifications")
	private String enableNotifications;

	@JsonProperty("flexcubeDbViewName")
	@Column(name = "flexcube_db_view_name")
	private String flexcubeDbViewName;

	@JsonProperty("downloadReceiptsServiceId")
	@Column(name = "download_receipts_service_id")
	private String downloadReceiptsServiceId;

	@JsonProperty("downloadReceiptsOperationId")
	@Column(name = "download_receipts_operation_id")
	private String downloadReceiptsOperationId;

	@JsonProperty("notificationType")
	@Column(name = "notification_type")
	private String notificationType;

	@JsonProperty("fileTypeFormat")
	@Column(name = "file_type_format")
	private String fileTypeFormat;

	@CreatedDate
	@Temporal(TemporalType.TIMESTAMP)
	private Date createdDate;

	@CreatedBy
	private Integer createdBy;

	@LastModifiedDate
	@Temporal(TemporalType.TIMESTAMP)
	private Date updatedDate;

	@LastModifiedBy
	private Integer modifiedBy;

	private Integer versionNo;

	private Integer authorizedBy;

	private Date authorizedDate;

	private String authorizedStatus;
	
	private String operation;	
	
	@Column(name = "download_recpt_cron_expn")
    private String downloadRecptCronExpn;
	
	@Column(name = "send_notifications_cron_expn")
    private String sendNotificationsCronExpn;
	
	@Column(name = "scheduler_time_details")
    private String schedulerTimeDetails;
	
    @Column(name = "active_status")
    private String activeStatus;

}