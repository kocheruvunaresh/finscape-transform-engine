package com.finscape.commonlib.request;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class TransferTypeSearch extends BaseReq {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private int id;

	private String transactionType;

	private String transactionTypeDesc;

	private String prefix;

	private String prefix2;

	private String uri;

	private String uri2;

	private String url;

	private String prefixFlagRequired;

	private String prefixValue;

	@Min(0)
	private int page;

	@Min(0)
	private int size;

}
