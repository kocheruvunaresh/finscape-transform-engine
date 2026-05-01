package com.finscape.commonlib.model;

import java.io.Serializable;

import lombok.Data;

@Data
public class RoleIdVersionCmpKey implements Serializable {

	private static final long serialVersionUID = 1L;

	private long roleId;

	private long versionNo;
}
