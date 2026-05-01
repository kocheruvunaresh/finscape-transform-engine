
package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class CloningOperationRequest extends BaseReq {

	private String operationId;

	private String apiName;

	private String apiDescription;

}
