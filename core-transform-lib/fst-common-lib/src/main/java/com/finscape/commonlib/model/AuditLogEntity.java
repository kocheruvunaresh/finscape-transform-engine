/*******************************************************************************
 * Copyright (c) 2021 Finscape Technologies.
 * All rights reserved. 
 * 
 * No part of this work may be reproduced, stored in a retrieval system, adopted
 * or transmitted in any form or by any means,electronic,mechanical,photographic,
 * graphic,optic recording or otherwise, translated in any language without the 
 * prior written permission of Finscape Technologies.
 * 
 *******************************************************************************/

package com.finscape.commonlib.model;


import java.io.Serializable;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import lombok.Data;

/******************************************************************************/
/**
 * Entity class to store request, response details in DB
 *
 */
@Data
@Entity
@Table(name = "apimgr_reqresp_audit")
public class AuditLogEntity implements Serializable {
	
	private static final long serialVersionUID = -9018375190624778850L;
	
	@Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "apimgr_reqresp_audit_seq")
    @SequenceGenerator(name = "apimgr_reqresp_audit_seq", sequenceName = "apimgr_reqresp_audit_seq", allocationSize = 1)
	@Column(name = "audit_id")
	private int auditId;
	
	//@Lob
	//@Type(type="org.hibernate.type.TextType")
	@Column(name = "resp_object")
	private String respObject;
	
	@Column(name = "resp_time")
	private LocalDateTime respTime;
	
	//@Lob
	//@Type(type="org.hibernate.type.TextType")
	@Column(name = "req_object")
	private String reqObject;
	
	@Column(name = "req_time")
	private LocalDateTime reqTime;
	
	@Column(name = "user_id")
	private Integer userId;
	
	@Column(name = "response_status")
	private String responseStatus;
	
	@Column(name = "request_id")
	private String resquestId;
	
	@Column(name = "ip_address")
	private String ipAddress;
	
	//@Lob
	//@Type(type="org.hibernate.type.TextType")
	@Column(name = "client_name")
	private String clientName;
	
	@Column(name = "url_details")
	private String urlDetails;
	
	
}
