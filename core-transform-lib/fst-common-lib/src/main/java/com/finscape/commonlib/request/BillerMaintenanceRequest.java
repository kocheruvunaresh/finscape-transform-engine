package com.finscape.commonlib.request;

import lombok.Data;

@Data
public class BillerMaintenanceRequest extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = -4923638289634342211L;

	private Long id;

	private String billerName;

	private String billerDesc;

	private String transferType;

	private String billerMoreDetails;

	private String validationOperationId;

	private String validationServiceId;

	private String notificationServiceId;

	private String notificationOperationId;

	private String notificationRequiredFlag;

	private String enableNotifications;
	
	private String flexcubeDbViewName;

	private String downloadReceiptsServiceId;

	private String downloadReceiptsOperationId;

	private String notificationType;

	private String fileTypeFormat;

	private int versionNo;

	private String authorizedStatus;
	
	private String operation;
	
   // private String downloadRecptCronExpn;
	
    //private String sendNotificationsCronExpn;
	
    private String schedulerTimeDetails;

}
