package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class TransferTypeStatusRequest extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = -4923638289634342211L;

	private int id;

	private Integer versionNo;

}