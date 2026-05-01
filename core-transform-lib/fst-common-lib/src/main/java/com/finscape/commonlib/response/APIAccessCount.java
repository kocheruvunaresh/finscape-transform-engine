package com.finscape.commonlib.response;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class APIAccessCount {
	private List<APIAccCntDataSet> datasets = new ArrayList<APIAccCntDataSet>();
	private List<String> labels = new ArrayList<String>();
	private List<Map<String, String>> colors = new ArrayList<Map<String,String>>();
	
}
