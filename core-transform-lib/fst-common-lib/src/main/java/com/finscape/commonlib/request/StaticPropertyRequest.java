package com.finscape.commonlib.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class StaticPropertyRequest extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = -4467057324552888424L;

	@JsonProperty("id")
	private int id;

	@JsonProperty("prptyName")
	private String prptyName;

	@JsonProperty("prptyValue")
	private String prptyValue;

	@JsonProperty("versionNo")
	private int versionNo;

	@JsonProperty("authorizedStatus")
	private String authorizedStatus;
	
	@JsonProperty("operation")
	private String operation;

}
