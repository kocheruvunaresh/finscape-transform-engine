package com.finscape.commonlib.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class BillerReportRequest extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private String billerName;

	private LocalDate startDate;

	private LocalDate endDate;

	@Min(0)
	private int page;

	@Min(0)
	private int size;

}
