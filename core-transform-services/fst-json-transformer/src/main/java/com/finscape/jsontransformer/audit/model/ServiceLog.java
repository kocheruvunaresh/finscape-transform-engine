
package com.finscape.jsontransformer.audit.model;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceLog
{

    @JsonProperty( "serviceLogId" )
    private String serviceLogId;

    private Date   requestTimestamp;

    private String method;

    private String url;

    private String ipAddress;

    private int    requestSize;

    private String apiId;

    private String operationId;

    private String operationName;

    private String serviceId;

    private String serviceName;

    private String subscriptionId;

    private String userId;

    private String apiRegion;

    private double serviceTime;

    private double apiTime;

    private int    responseSize;

    private String cache;

    private int    backendResponseCode;

    private int    responseCode;

    private String status;

    private String serviceType;
}
