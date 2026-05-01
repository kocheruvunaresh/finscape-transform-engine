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
 * Entity for OTP_DTLS table
 *
 */
@Data
@NoArgsConstructor
@Entity
@Table(name = "otp_dtls")
public class OtpEntity implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "OTP_DTLS_ID")
	@SequenceGenerator(name = "OTP_DTLS_ID", sequenceName = "SEQ_OTP_DTLS", initialValue = 1, allocationSize = 1)
	@Column(name = "id")
	private int id;

	@Column(name = "otp_no")
	private String otpNo;

	@Column(name = "voucher_no")
	private String voucherNo;

	@Column(name = "amount")
	private BigDecimal amount;

	@Column(name = "process_name")
	private String processName;

	@Column(name = "otp_sent_status")
	private String otpSentStatus;

	@Column(name = "otp_used_status")
	private String otpUsedStatus;

	@Column(name = "otp_validity_date")
	private Date otpValidityDate;

	@Column(name = "created_at")
	private Date createdAt;

	@Column(name = "retry_count")
	private int retryCount;

	@Column(name = "redeem_stts")
	private String redeemStts;

	@Column(name = "redeem_date")
	private Date redeemDate;

	@Column(name = "ref_no")
	private String refNo;

}
