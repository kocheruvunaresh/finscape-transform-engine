package com.finscape.commonlib.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Pagination {

	private String isPaginationRequired;

	private int fromPage;

	private int toPage;

	private String operationType;

}
