
package com.finscape.jsontransformer.audit;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@MappedSuperclass
@EntityListeners( AuditingEntityListener.class )
public class Auditable< T >
{
    @CreatedBy
    @Column( name = "created_by" )
    @JsonIgnore
    private T    createdBy;

    @CreatedDate
    @Column( name = "created_date" )
    @JsonIgnore
    private Date createdDate;

    @LastModifiedBy
    @Column( name = "last_modified_by" )
    @JsonIgnore
    private T    lastModifiedBy;

    @LastModifiedDate
    @Column( name = "last_modified_date" )
    @JsonIgnore
    private Date lastModifiedDate;
}
