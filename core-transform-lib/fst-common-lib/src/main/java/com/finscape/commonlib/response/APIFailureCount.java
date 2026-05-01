package com.finscape.commonlib.response;


import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class APIFailureCount {
	private List<String> labels = new ArrayList<String>();
	private List<APIFailureCountDataset> datasets = new ArrayList<APIFailureCountDataset>();
}
