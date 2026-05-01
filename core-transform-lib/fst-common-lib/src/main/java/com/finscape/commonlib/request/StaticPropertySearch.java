package com.finscape.commonlib.request;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class StaticPropertySearch extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private int id;

	private String prptyName;

	private String prptyValue;

	@Min(0)
	private int page;

	@Min(0)
	private int size;

}
