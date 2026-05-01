package com.finscape.commonlib.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class APIFailureCountRS {
	private String operationname;
	private Integer count;
}
