package com.finscape.commonlib.dto;

import lombok.Data;

@Data
public class ISO8583Response {

	private String isoMessageStatus;
	private String isoStatusCode;
	private String txnRefNo;
	private Object reponseObj;
	private String cbsResponse;
}
