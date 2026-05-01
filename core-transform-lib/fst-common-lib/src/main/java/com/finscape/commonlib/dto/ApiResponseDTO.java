package com.finscape.commonlib.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApiResponseDTO {
	
	@JsonProperty("Result")
	private int result;
	
	@JsonProperty("Message")
	private String message;
}
