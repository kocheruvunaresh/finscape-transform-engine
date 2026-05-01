package com.finscape.commonlib.request;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class AuditTrailSearch implements Serializable {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private Date startDate;

	private Date endDate;

	private Date createdDate;

	private String serviceName;

	private String operationName;

	@Min(0)
	private int page;

	@Min(0)
	private int size;

}