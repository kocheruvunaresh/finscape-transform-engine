package com.finscape.commonlib.model;

public enum ServiceType {
	
	JSON2SOAP("Json2Soap"), JSON2ISO("ISOAdapter"), JSON2JSON("JSONAdapter"), JSON2DB("DBAdapter"), JSON2XML("XMLAdapter"),
	SFTPTRANSFER("SFTPFIleTransfer"), SWIFT("SWIFTAdapter"), ORCHESTRATION("Orchestration"), EMAIL("EmailAdapter");

	private String type;

	private ServiceType(String type) {
		this.setType(type);
	}

	public String value() {
		return name();
	}

	public static ServiceType fromValue(String v) {
		return valueOf(v);
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}
}
