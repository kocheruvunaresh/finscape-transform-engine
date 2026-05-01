package com.finscape.commonlib.model;

import java.io.Serializable;

import lombok.Data;

@Data
public class TransferTypeIdVersionCmpKey implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer id;

	private int versionNo;
}
