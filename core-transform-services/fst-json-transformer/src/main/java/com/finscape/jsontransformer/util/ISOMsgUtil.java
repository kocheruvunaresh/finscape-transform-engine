package com.finscape.jsontransformer.util;

import java.util.Map;

import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.springframework.stereotype.Component;

import com.finscape.commonlib.dto.ISO8583Response;

import lombok.extern.log4j.Log4j2;

@Component
@Log4j2
public class ISOMsgUtil {

	public static String drcr_ind;
	static int offset;

	public void getISOFiled(ISOMsg msg) {
		String transResponse = "";
		log.info("----ISO MESSAGE-----");
		try {
			log.info("  MTI : " + msg.getMTI());
			for (int i = 1; i <= msg.getMaxField(); i++) {
				if (msg.hasField(i)) {
					log.info("    Field-" + i + " : " + msg.getString(i));
					String val = msg.getString(i);

					if (i == 39) {
						if (val.equals("00")) {
							log.info("Transaction successful");
							transResponse = "Transaction successful";
						} else if (val.equals("12")) {
							log.info("Invalid transaction");
							transResponse = "Invalid transaction";
						} else if (val.equals("13")) {
							log.info("Invalid amount");
							transResponse = "Invalid amount";
						} else if (val.equals("39")) {
							log.info("No credit account");
							transResponse = "No credit account";
						} else if (val.equals("51")) {
							log.info("Insufficient Funds");
							transResponse = "Insufficient Funds";

						} else if (val.equals("91")) {
							log.info("Issuer or switch inoperative");
							transResponse = "Issuer or switch inoperative";
						} else if (val.equals("96")) {
							log.info("System mulfunction");
							transResponse = "System mulfunction";
						} else if (val.equals("98")) {
							log.info("Exceeds cash limit");
							transResponse = "Exceeds cash limit";
						} else {

							log.info("Transaction failed");
							log.info(msg.getString(i));
						}
					}

					if (i == 54) {
						String ac_type = val.substring(0, 2);
						log.info("Account type is " + ac_type);
						String amount_type = val.substring(2, 4);
						log.info("Amount type is " + amount_type);
						String ccy_code = val.substring(4, 7);
						log.info("Currency code is " + ccy_code);
						drcr_ind = val.substring(7, 8);
						log.info("DRCR Indicator     " + drcr_ind);
						Integer ledg_bal_from = Integer.valueOf(Integer.parseInt(val.substring(8, 20)));
						log.info("Ledger balance from account " + ledg_bal_from);

					}

				}

			}

		} catch (ISOException e) {
			e.printStackTrace();
		} finally {
			log.info("--------------------");
		}
	}

	public ISO8583Response getTransactionStatus(ISOMsg msg, Map<String, String> destinationrequestMap) {
		ISO8583Response resp=new ISO8583Response();
		log.info("----ISO RESPONSE MESSAGE-----");
		try {
			String reservedField125 ="";
			String reservedField126 ="";
			log.info(" MTI : " + msg.getMTI());
			for (int i = 1; i <= msg.getMaxField(); i++) {
				if (msg.hasField(i)) {
					log.info("    Field-" + i + " : " + msg.getString(i));
					String val = msg.getString(i);
					if (i == 39) {
						resp.setIsoStatusCode(val);
						if ("000".equals(val) || "114".equals(val)  ) {
							resp.setIsoMessageStatus("Financial Transaction has been approved");
						//} else if ("114".equals(val)  ) {
							//resp.setIsoMessageStatus("Invalid account number");
						} else if ("115".equals(val)) {
							resp.setIsoMessageStatus("Request function not supported");
						} else if ("116".equals(val)) {
							resp.setIsoMessageStatus("Insufficient funds");
 						} else if ("119".equals(val)) {
 							resp.setIsoMessageStatus("Transaction not permitted to card holder");
						} else if ("121".equals(val)) {
							resp.setIsoMessageStatus("Withdrawal amount limit exceeded");
						} else if ("180".equals(val)) {
							resp.setIsoMessageStatus("Transfer limit exceeded");
						} else if ("182".equals(val)) {
							resp.setIsoMessageStatus("Not all Cheques could be stopped");
						} else if ("183".equals(val)) {
							resp.setIsoMessageStatus("Cheque not issued to this account");
						} else if ("800".equals(val)) {
							resp.setIsoMessageStatus("Network message was accepted");
						} else if ("902".equals(val)) {
							resp.setIsoMessageStatus("Invalid transaction");
						} else if ("904".equals(val)) {
							resp.setIsoMessageStatus("Format error");
						} else if ("906".equals(val)) {
							resp.setIsoMessageStatus("Cut-over in progress");
						} else if ("907".equals(val)) {
							resp.setIsoMessageStatus("card issuer inoperative");
						} else if ("909".equals(val)) {
							resp.setIsoMessageStatus("System malfunction");
						} else if ("911".equals(val)) {
							resp.setIsoMessageStatus("Card issuer time out");
						} else if ("913".equals(val)) {
							resp.setIsoMessageStatus("Duplicate transaction ID");
						} else {
							resp.setIsoMessageStatus("Transaction failed");
						}
					}
					if (i == 125) {
						if (destinationrequestMap.get("125").equals(val)) {
							reservedField125 = "";
						} else {
							reservedField125 = val;
						}
					}
					if (i == 126) {
						if (destinationrequestMap.get("125").equals(val)) {
							reservedField126 = "";
						} else {
							reservedField126 = val;
						}
					}
					if (i == 37) {
						resp.setTxnRefNo(val);
					}
					/*if (i == 54) {
						String ac_type = val.substring(0, 2);
						log.info("Account type is " + ac_type);
						String amount_type = val.substring(2, 4);
						log.info("Amount type is " + amount_type);
						String ccy_code = val.substring(4, 7);
						log.info("Currency code is " + ccy_code);
						drcr_ind = val.substring(7, 8);
						log.info("DRCR Indicator     " + drcr_ind);
						String ledg_bal_from = val.substring(8, 19);
						log.info("Ledger balance from account " + ledg_bal_from);
					}*/
				}
			}
			resp.setCbsResponse( reservedField125+reservedField126);
			log.info("getIsoMessageStatus  == "+resp.getIsoMessageStatus());
			log.info("getCbsResponse  == "+resp.getCbsResponse ());
		} catch (ISOException e) {
//			/resp.setReponseStr(e.getMessage());
			e.printStackTrace();
		} finally {
			log.info("--------------------");
		}
		return resp;
	}

	public String getTxnRefNo(ISOMsg msg) {
		String txnRefNo = "";
		log.info("----ISO MESSAGE Naresh -----");
		try {
			log.info("  MTI : " + msg.getMTI());
			for (int i = 1; i <= msg.getMaxField(); i++) {
				if (msg.hasField(i)) {
					log.info("    Field-" + i + " : " + msg.getString(i));
					String val = msg.getString(i);

					if (i == 37) {
						txnRefNo = val;
					}
				}
			}

		} catch (ISOException e) {
			e.printStackTrace();
		} finally {
			log.info("--------------------");
		}
		return txnRefNo;
	}

	public static String getFieldLengths(String f127_22) {
		int lengthOfLength = Integer.toString(f127_22.length()).length();
		int lengthOf = f127_22.length();
		String value = lengthOfLength + "" + lengthOf + "" + f127_22;
		return value;
	}

	public String iso_response_code(String code) {
		String trn_response = "";

		if (code.equals("00")) {

			trn_response = "Transaction successful";
		} else if (code.equals("12")) {

			trn_response = "Transaction failed : Invalid transaction";
		} else if (code.equals("13")) {

			trn_response = "Transaction failed : Invalid amount";
		} else if (code.equals("39")) {

			trn_response = "Transaction failed : No credit account";
		} else if (code.equals("51")) {

			trn_response = "Transaction failed : Insufficient Funds";
		} else if (code.equals("91")) {

			trn_response = "Transaction failed : Issuer or switch inoperative";
		} else if (code.equals("96")) {

			trn_response = "Transaction failed : System mulfunction";
		} else if (code.equals("98")) {

			trn_response = "Transaction failed : Exceeds cash limit";
		} else {

			trn_response = "Transaction failed : Transaction failed";
		}

		return trn_response;
	}

	private String getData(String f127_22, int size) {
		return f127_22.substring(offset, offset += size);
	}

}
