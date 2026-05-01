package com.finscape.commonlib.dto;

import java.util.Date;

import org.springframework.stereotype.Component;

import com.finscape.commonlib.model.ServiceType;
import lombok.Data;

/**
 * @author Naresh
 *
 */

@Component
@Data
public class BillerMaintenanceDTO {

	private Long id;

	private String billerName;

	private String billerDesc;

	private String billerMoreDetails;

	private String validationOperationId;

	private String validationServiceId;

	private String validationServiceName;

	private double validationServiceVersion;

	private String validationOperationName;

	private String notificationServiceId;

	private String notificationOperationId;

	private String notificationServiceName;

	private String notificationOperationName;

	private Double notificationServiceVersion;

	private String notificationRequiredFlag;

	private String flexcubeDbViewName;

	private String notificationType;

	private String fileTypeFormat;

	private ServiceType serviceType;

	private String apiManagerUrl;

	private String receiptDetails;

	private String downloadReceiptsServiceId;

	private String downloadReceiptsOperationId;

	private String transferType;

	private Date createdDate;

	private Integer createdBy;

	private Date updatedDate;

	private Integer modifiedBy;

	private int versionNo;

	private Integer authorizedBy;

	private Date authorizedDate;

	private String authorizedStatus;

	private int userId;

	private String downloadReceiptsServiceName;

	private Double downloadReceiptsServiceVersion;

	private String downloadReceiptsOperationName;

	private int receiptId;

	private int retryCount;

	private String downloadRecptCronExpn;

	private String sendNotificationsCronExpn;

    private String schedulerTimeDetails;
    
    private String activeStatus;

}