package com.finscape.commonlib.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author Naresh
 *
 */

@JsonIgnoreProperties
@Data
@EqualsAndHashCode(callSuper = false)
public class EnableDRRequest extends BaseReq{

	@JsonProperty("id")
	private String id;

	@JsonProperty("param")
	private String param;

	@JsonProperty("status")
	private String status;

}