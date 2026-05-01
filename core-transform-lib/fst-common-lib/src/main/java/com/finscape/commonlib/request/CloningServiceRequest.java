
package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class CloningServiceRequest extends BaseReq{

	private String serviceId;

	private String name;

	private Double version;

}
