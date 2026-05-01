package com.finscape.commonlib.dto;

import java.util.Set;

import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.model.StatusType;

import lombok.Data;

@Data
public class ServiceDefinitionListDTO {

	private String serviceID;

	private String name;

	private Double version;

	private ServiceType serviceType;

	private String category;

	private String module;

	private StatusType status = StatusType.ACTIVE;

	private Set<OperationListDTO> operations;

}