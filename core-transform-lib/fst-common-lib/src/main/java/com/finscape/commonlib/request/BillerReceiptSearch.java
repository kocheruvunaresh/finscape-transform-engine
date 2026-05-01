package com.finscape.commonlib.request;

import java.io.Serializable;
import java.util.Date;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class BillerReceiptSearch implements Serializable {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	
	private String billerName;

	private Date startDate;

	private Date endDate;

	private Date notificationDate;

	@Min(0)
	private int page;

	@Min(0)
	private int size;

}
