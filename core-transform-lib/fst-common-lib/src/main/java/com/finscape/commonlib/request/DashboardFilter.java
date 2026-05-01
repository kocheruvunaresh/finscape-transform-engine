package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class DashboardFilter extends BaseReq{

	private String operationId;

	private String channelName;

	private String dateRange;

	private String fromDate;

	private String toDate;
}
