package com.finscape.commonlib.model;

public enum AccountHolderIdType {
	
	MSISDN("msisdn"), EMAIL("email"), UUID("party_code");
	
	private String type;

	private AccountHolderIdType(String type) {
		this.setType(type);
	}
	
	public String value() {
		return name();
	}

	public static AccountHolderIdType fromValue(String v) {
		return valueOf(v);
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

}
