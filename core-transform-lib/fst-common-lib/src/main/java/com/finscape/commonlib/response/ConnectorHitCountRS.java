package com.finscape.commonlib.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConnectorHitCountRS {
	private String connector;
	private Integer count;
}