package com.finscape.commonlib.request;

import java.time.LocalDate;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class AuditTrailRequest extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private LocalDate startDate;

	private LocalDate endDate;

	private LocalDate createdDate;

	private String serviceName;

	private String operationName;

}
