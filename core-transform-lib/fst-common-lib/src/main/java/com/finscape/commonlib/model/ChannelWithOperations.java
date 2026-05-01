package com.finscape.commonlib.model;

import java.util.ArrayList;
import java.util.List;

import com.finscape.commonlib.model.Operation;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChannelWithOperations {
	private String channelName;
	private String channelId;
	private List<Operation> operations = new ArrayList<Operation>();
}
