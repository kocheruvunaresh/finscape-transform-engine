package com.finscape.commonlib.model;

import java.io.Serializable;

import lombok.Data;

@Data
public class ChannelOpnIdVersionCmpKey implements Serializable {

	private static final long serialVersionUID = 1L;

	private String channelId;

	private int versionNo;
}
