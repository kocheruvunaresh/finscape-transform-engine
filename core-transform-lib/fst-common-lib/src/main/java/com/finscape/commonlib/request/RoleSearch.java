package com.finscape.commonlib.request;

import jakarta.validation.constraints.Min;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class RoleSearch extends BaseReq {

	private static final long serialVersionUID = 1L;

	@Min(0)
	private int page;

	@Min(0)
	private int size;
}
