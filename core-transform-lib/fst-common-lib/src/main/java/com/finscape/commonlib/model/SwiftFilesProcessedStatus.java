package com.finscape.commonlib.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;
import lombok.EqualsAndHashCode;

@JsonInclude( JsonInclude.Include.NON_NULL )
@JsonIgnoreProperties( { "hibernateLazyInitializer", "handler" } )
@Entity
@EntityListeners( AuditingEntityListener.class )
@Table( name = "swift_files_processed_status" )
@Data
@EqualsAndHashCode( callSuper = false )
public class SwiftFilesProcessedStatus extends Auditable< String >
{
    @Id
//    @GeneratedValue( strategy = GenerationType.IDENTITY )
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "seq_swift_files_processed_status")
    @SequenceGenerator(name = "seq_swift_files_processed_status", sequenceName = "seq_swift_files_processed_status", allocationSize = 1)
    private Long    id;

    @Column( name = "swift_definition_id" )
    private Integer  definitionId;

    @Column( name = "originalSourceFileName" )
    private String  originalSourceFileName;

    @Column( name = "sourceFilePath" )
    private String  sourceFilePath;

    @Column( name = "destinationFilePath" )
    private String  destinationFilePath;

    @Column( name = "backupFilePath" )
    private String  backupFilePath;

    @Column( name = "processed" )
    private boolean isProcessed;

    private Date    processedOn;

    private String  remarks;

    @Column( name = "source_request" )
    private String  sourceRequest;

    @Column( name = "destination_response" )
    private String  destinationResponse;

    @Column( name = "status" )
    private String  status;
    
}
