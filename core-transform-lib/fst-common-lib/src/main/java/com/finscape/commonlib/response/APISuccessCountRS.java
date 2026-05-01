package com.finscape.commonlib.response;


import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class APISuccessCountRS {
	private String operationname;
	private Integer count;
}
