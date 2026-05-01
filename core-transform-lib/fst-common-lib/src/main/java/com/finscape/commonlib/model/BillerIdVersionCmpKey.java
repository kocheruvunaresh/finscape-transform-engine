package com.finscape.commonlib.model;

import java.io.Serializable;

import lombok.Data;

@Data
public class BillerIdVersionCmpKey implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;

	private int versionNo;
}
