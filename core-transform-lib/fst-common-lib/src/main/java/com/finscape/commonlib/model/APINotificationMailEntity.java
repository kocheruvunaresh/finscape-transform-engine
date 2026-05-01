package com.finscape.commonlib.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import lombok.Data;

@Data
@Entity
@EntityListeners( AuditingEntityListener.class )
@Table(name = "api_alert_mail_prop")
public class APINotificationMailEntity {

	@Id
    @Column(name = "id")
    private Integer id;
    
    private String fromMailId;
    
    private String toMailId;

    private String ccMailId;
    
    private String subject;
    
    //INSERT INTO api_alert_mail_prop (id, cc_mail_id, from_mail_id, to_mail_id, subject)
    //VALUES('1', 'atheeb.rahman@finscape.io,Naresh32@gmail.com,', 'Naresh@gmail.com', 'Naresh@gmail.com,Naresh32@gmail.com,', 'ZANACO - Prudential - Bancassurance GL statement - ');

}