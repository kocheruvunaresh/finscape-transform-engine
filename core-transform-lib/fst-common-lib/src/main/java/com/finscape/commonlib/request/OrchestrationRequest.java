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
public class OrchestrationRequest extends BaseReq{

	@JsonProperty("serviceId")
	private String serviceId;

	@JsonProperty("operationId")
	private String operationId;

	@JsonProperty("apiName")
	private String apiName;

	@JsonProperty("apiDescription")
	private String apiDescription;

	@JsonProperty("appOperationName")
	private String appOperationName;

	@JsonProperty("name")
	private String name;

	@JsonProperty("orchServiceId")
	private String orchServiceId;

	@JsonProperty("orchOperationId")
	private String orchOperationId;

	@JsonProperty("apiSequence")
	private int apiSequence;

	@JsonProperty("retryCount")
	private int retryCount;

	@JsonProperty("processLogicFilename")
	private String processLogicFilename;

	@JsonProperty("operationMode")
	private String operationMode;

}