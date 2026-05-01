package com.finscape.commonlib.model;

import java.io.Serializable;

import lombok.Data;

@Data
public class ChannelIdVersionCmpKey implements Serializable {

	private static final long serialVersionUID = 1L;

	private String id;

	private Integer versionNo;
}
