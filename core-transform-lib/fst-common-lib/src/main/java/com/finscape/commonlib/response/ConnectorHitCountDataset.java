package com.finscape.commonlib.response;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class ConnectorHitCountDataset {
	private List<Integer> data = new ArrayList<Integer>();
	private String label;
}
