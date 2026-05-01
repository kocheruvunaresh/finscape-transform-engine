package com.finscape.commonlib.request;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class LoginUserSearch extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private long id;

	private String userName;

	@Min(0)
	private int page;

	@Min(0)
	private int size;

}
