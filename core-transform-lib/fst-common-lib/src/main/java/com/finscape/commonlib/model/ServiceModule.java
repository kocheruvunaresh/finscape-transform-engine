package com.finscape.commonlib.model;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
@Getter
@Setter
@ToString
public class ServiceModule {
	
	@JsonProperty("name")
	private String name;
	
	@JsonProperty("operations")
	private List<ServiceOperation> operations = new ArrayList<ServiceOperation>();
}
