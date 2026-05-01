package com.finscape.commonlib.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name="chart_colors")
@Setter
@Getter
public class ChartColors {
	
	@Id
	@Column(name="id")
	@JsonProperty("id")
	private Integer id;
	
	@Column(name="color_code")
	@JsonProperty("colorCode")
	private String colorCode;
}
