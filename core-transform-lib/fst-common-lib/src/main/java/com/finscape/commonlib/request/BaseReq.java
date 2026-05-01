package com.finscape.commonlib.request;

import java.io.Serializable;

import lombok.Data;

@Data
public class BaseReq implements Serializable {

	private static final long serialVersionUID = 1L;
	
	private String requestId;
	
	private Integer userId;

}
