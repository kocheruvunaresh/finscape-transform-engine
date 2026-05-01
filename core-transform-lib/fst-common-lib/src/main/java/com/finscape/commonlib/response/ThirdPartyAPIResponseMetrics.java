package com.finscape.commonlib.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ThirdPartyAPIResponseMetrics {
	private String service;
	private String avg;
	private String max;
	private String min;
	private String total;
	private String count;
}
