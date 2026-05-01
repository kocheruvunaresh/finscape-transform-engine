
package com.finscape.commonlib.model;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@JsonInclude( JsonInclude.Include.NON_NULL )
@EqualsAndHashCode( callSuper = false )
@Data
@Setter
@Getter
@ToString
@Entity
@Table( name = "operation_json_mapping" )
//@TypeDef( name = "jsonb", typeClass = JsonBinaryType.class )
public class OperationMapping extends Auditable< String > implements Serializable
{
    private static final long serialVersionUID = -3432984247258495805L;

    @Id
    @GeneratedValue( strategy = GenerationType.AUTO )
    @Column( name = "id", length = 25 )
    @JsonIgnore
    private Integer           id;

    @Column( name = "operation_id", length = 1000 )
    private String            operationId;

    @Column( name = "service_id", length = 1000 )
    private String            serviceId;

    @Column( name = "request_json_name", length = 2000 )
    private String            requestJsonName;

    //@Type( type = "jsonb" )
    @Column( name = "request_json_data")
    private String            requestJsonData;

    @Column( name = "response_json_name", length = 2000 )
    private String            responseJsonName;

    //@Type( type = "jsonb" )
    @Column( name = "response_json_data")
    private String            responseJsonData;

}
