package com.finscape.commonlib.model;

public enum SystemType {
	
	FLEXCUBE("WebService"), PAYTM("PAYTM"), MTN("MTN"), OTHERS("OTHERS"), FINACLE("FINACLE"), AXIS_Service("AXIS_Service"),
	Service_With_https("Service_With_https"), Service_Without_https("Service_Without_https");

	private String type;

	SystemType(String type) {
		this.setType(type);
	}

	public String value() {
		return name();
	}

	public static SystemType fromValue(String v) {
		return valueOf(v);
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}
}
