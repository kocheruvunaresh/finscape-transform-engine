package com.finscape.commonlib.model;

import java.io.Serializable;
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
 * Entity for biller_receipt_dtls table
 *
 */

@Data
@NoArgsConstructor
@Entity
@Table(name = "biller_receipt_dtls")
public class BillerReceiptEntity implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "biller_payment_dtls_ID")
	@SequenceGenerator(name = "biller_payment_dtls_ID", sequenceName = "seq_biller_payment_dtls", initialValue = 1, allocationSize = 1)
	@Column(name = "receipt_id")
	private int receiptId;

	@Column(name = "biller_name")
	private String billerName;

	@Column(name = "ac_entry_sr_no")
	private String acEntrySrNo;

	@Column(name = "ac_no")
	private String acNo;

	@Column(name = "trn_dt")
	private String trnDt;

	@Column(name = "amount")
	private String amount;

	@Column(name = "description")
	private String description;

	@Column(name = "student_no")
	private String studentNo;

	@Column(name = "student_name")
	private String studentName;

	@Column(name = "notification_stts")
	private String notificationStts;

	@Column(name = "retry_count")
	private int retryCount;

	@Column(name = "notification_date")
	private Date notificationDate;

	@Column(name = "receipt_details")
	private String receiptDetails;

	@Column(name = "destination_request")
	private String destinationRequest;

	@Column(name = "destination_response")
	private String destinationResponse;

}
