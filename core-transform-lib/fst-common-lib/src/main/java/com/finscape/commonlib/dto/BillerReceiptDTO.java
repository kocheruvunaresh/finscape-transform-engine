package com.finscape.commonlib.dto;

import java.util.Date;

import lombok.Data;

@Data
public class BillerReceiptDTO {

	private int receiptId;
	private String billerName;
	private String acEntrySrNo;
	private String acNo;
	private String trnDt;
	private String amount;
	private String description;
	private String studentNo;
	private String studentName;
	private String notificationStts;
	private int retryCount;
	private Date notificationDate;
	private String receiptDetails;
	private String destinationRequest;
	private String destinationResponse;

}
