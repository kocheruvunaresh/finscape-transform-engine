/*******************************************************************************
 * Copyright (c) 2016 Finscape Technologies.
 *
 * All rights reserved.  No part of this work may be reproduced, stored in a retrieval system,
 * adopted or transmitted in any form or by any means, electronic, mechanical, photographic,
 * graphic, optic recording or otherwise, translated in any language or computer language, without
 * the prior written permission of Finscape Technologies.
 * Finscape Technologies 
 * 227, 5th Main Rd, Indira Nagar II Stage,
 * Hoysala Nagar, Indiranagar, Bengaluru, 
 * Karnataka 560038, India
 *******************************************************************************/
package com.finscape.commonlib.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import lombok.Data;
import lombok.NoArgsConstructor;

/* -------------------------------------------------------------------------- */
/**
 * Entity for kuva_audit_log table
 *
 */
@Data
@NoArgsConstructor
@Entity
@Table(name = "kuva_audit_log")
public class KuvaAuditEntity implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "kuva_audit_log_ID")
	@SequenceGenerator(name = "kuva_audit_log_ID", sequenceName = "seq_kuva_audit_log", initialValue = 1, allocationSize = 1)
	@Column(name = "id")
	private int id;

	@Column(name = "voucher_no")
	private String voucherNo;

	@Column(name = "amount")
	private BigDecimal amount;

	@Column(name = "process_name")
	private String processName;

	@Column(name = "source_request")
	private String sourceRequest;

	@Column(name = "source_request_date")
	private Date sourceRequestDate;
	
	@Column(name = "kuva_lookup_request")
	private String kuvaLookupRequest;

	@Column(name = "kuva_lookup_response")
	private String kuvaLookupResponse;

	@Column(name = "sanctionscreen_request")
	private String sanctionscreenRequest;

	@Column(name = "sanctionscreen_response")
	private String sanctionscreenResponse;

	@Column(name = "kyc_request")
	private String kycRequest;

	@Column(name = "kyc_response")
	private String kycResponse;

	@Column(name = "sendsms_request")
	private String sendsmsRequest;

	@Column(name = "sendsms_response")
	private String sendsmsResponse;

	@Column(name = "source_response")
	private String sourceResponse;

	@Column(name = "source_response_date")
	private Date sourceResponseDate;

	@Column(name = "created_at")
	private Date createdAt;

	@Column(name = "redeem_date")
	private Date redeemDate;

	@Column(name = "redeem_stts")
	private String redeemStts;

	@Column(name = "ip_address")
	private String ipAddress;
	
	@Column(name = "kuva_bookcashout_request")
	private String kuvaBookCashoutRequest;

	@Column(name = "kuva_bookcashout_response")
	private String kuvaBookcashoutResponse;
	
	@Column(name = "kuva_cashoutconfirm_response")
	private String kuvacashoutConfirmResponse;

}
