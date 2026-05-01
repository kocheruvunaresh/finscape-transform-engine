package com.finscape.commonlib.response;

import java.util.Date;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class APIAccCntResultSet {
	private Integer rownumber;
	private Integer count;
	private String operationname;
	private Date date1;
}
