package com.finscape.commonlib.request;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class IpWhitelistSearch extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private int id;

	private String ipAddress;

	private String ipDesc;

	@Min(0)
	private int page;

	@Min(0)
	private int size;

}
