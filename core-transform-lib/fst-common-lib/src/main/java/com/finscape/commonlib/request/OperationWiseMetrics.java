package com.finscape.commonlib.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OperationWiseMetrics {
	private String operation;
	private String avg;
	private String max;
	private String min;
	private String total;
	private String count;
	
}