package com.finscape.commonlib.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.finscape.commonlib.request.BaseReq;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author Naresh
 *
 */

@JsonIgnoreProperties
@Data
@EqualsAndHashCode(callSuper = false)
public class APIAlertDTO extends BaseReq{

	private String serviceName;

	private String version;

	private String operationName;

	private String url;

}