package com.finscape.commonlib.model;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.*;
import java.util.Date;

@Entity
@EntityListeners( AuditingEntityListener.class )
@Table( name = "audittrail" )
@Data
@EqualsAndHashCode( callSuper = false )
@Getter
@Setter
public class AuditTrail extends Auditable< String >
{
	
    @Id
    @Column( name = "id" )
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "audit_DBid_sequence")
    @SequenceGenerator(name = "audit_DBid_sequence", sequenceName = "AUDIT_TRAIL_ID_SEQ", allocationSize = 1)
    private long auditTrailId;

    //@ColumnTransformer( read = "pgp_sym_decrypt(source_request::bytea, '" + KEY +"' )", write = "pgp_sym_encrypt(?, '" + KEY +"' )" )
    //@Column(columnDefinition = "TEXT")
    @Column( name = "source_request" )
    private String  sourceRequest;

    //@ColumnTransformer( read = "pgp_sym_decrypt(destination_request::bytea, '" + KEY +"' )", write = "pgp_sym_encrypt(?, '" + KEY +"' )" )
    //@Column(columnDefinition = "TEXT")
    @Column( name = "destination_request" )
    private String  destinationRequest;

    //@ColumnTransformer( read = "pgp_sym_decrypt(source_response::bytea, '" + KEY +"' )", write = "pgp_sym_encrypt(?, '" + KEY +"' )" )
    //@Column(columnDefinition = "TEXT")
    @Column( name = "source_response" )
    private String  sourceResponse;

    //@ColumnTransformer( read = "pgp_sym_decrypt(destination_response::bytea, '" + KEY +"' )", write = "pgp_sym_encrypt(?, '" + KEY +"' )" )
    //@Column(columnDefinition = "TEXT")
    @Column( name = "destination_response" )
    private String  destinationResponse;

    @Column( name = "source_request_date" )
    private Date    sourceRequestDate;

    @Column( name = "source_response_date" )
    private Date    sourceResponseDate;

    @Column( name = "destination_request_date" )
    private Date    destinationRequestDate;

    @Column( name = "destination_response_date" )
    private Date    destinationResponseDate;

    private String  status;

    @Column( name = "status_description" )
    private String  statusDescription;

    @Column( name = "serviceid" )
    private String  serviceID;

    @Column( name = "service_name" )
    private String  serviceName;

    @Column( name = "service_type" )
    private String  serviceType;

    @Column( name = "operationid" )
    private String  operationID;

    @Column( name = "operation_name" )
    private String  operationName;

    @Column( name = "api_id" )
    private String  apiId;

    @Column( name = "subscription_key" )
    private String  subscriptionKey;

    @Column( name = "user_id" )
    private String  userId;

    @Column( name = "channel_type" )
    private String  channelType;

    @Column( name = "channel_name" )
    private String  channelName;

    private String  method;

    private String  url;

    @Column( name = "ip_address" )
    private String  ipAddress;

    @Column( name = "api_region" )
    private String  apiRegion;

    @Column( name = "service_time" )
    private Long    serviceTime;

    @Column( name = "api_time" )
    private Long    apiTime;

    @Column( name = "response_size" )
    private Integer responseSize;

    @Column( name = "request_size" )
    private Integer requestSize;

    private String  cache;

    @Column( name = "audit_ref_no" )
    private String  auditRefNo;

    @Column( name = "backend_response_code" )
    private int     backendResponseCode;

    @Column( name = "response_code" )
    private int     responseCode;

    @Column( name = "dr_url_enabled_status" )
    private String  drUrlEnabledStatus;

}
