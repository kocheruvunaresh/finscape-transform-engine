package com.finscape.commonlib.request;

import jakarta.validation.constraints.Min;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class BillerMaintenanceSearch extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private Long id;

	private String billerName;

	private String billerDesc;

	private String billerMoreDetails;

	private String validationOperationId;

	private String validationServiceId;
	
	@Min(0)
	private int page;

	@Min(0)
	private int size;

}
