package com.finscape.configurator.service;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.finscape.commonlib.model.Catalogue;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
@Getter
@Setter
@ToString
public class API {
	
	@JsonProperty("count")
	private Integer count;
	
	@JsonProperty("data")
	private List<Catalogue> data;
}
