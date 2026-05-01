package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class TransferTypeRequest extends BaseReq {

	private int id;

	private String transactionType;

	private String transactionTypeDesc;

	private String prefix;

	private String prefix2;

	private String uri;

	private String uri2;

	private String url;

	private String prefixFlagRequired;

	private String prefixValue;

	private String additionalFields;

	private String apiServiceId;

	private String apiOperationId;

	private int versionNo;

	private String authorizedStatus;

	private String cdataFlag;

	private String operation;

}
