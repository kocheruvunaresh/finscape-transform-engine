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
package com.finscape.jsontransformer.util;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.apache.tomcat.util.codec.binary.Base64;
import org.bouncycastle.util.encoders.Hex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class HMACEncryption {

	private static Logger logger = LoggerFactory.getLogger(HMACEncryption.class);

	public static final String AES_KEY = "20E38214tC181205";
	private static final String ALGORITHM = "HmacSHA256";

	public static void maina(String[] args) throws NoSuchAlgorithmException, InvalidKeyException {
		try {
			String message = System.currentTimeMillis() + "." + "{\r\n" + "    \"redeemCode\": \"QWE123RTY\",\r\n"
					+ "    \"BranchId\": \"TestBranchName\",\r\n" + "    \"TellerId\": \"TestTellerName\",\r\n"
					+ "    \"TransactionId\": \"\"\r\n" + "}";

			String secretKey = "testKey";

			//hmacEncryption(message, secretKey);
		} catch (Exception e) {
			System.out.println("Error");
		}
	}

	public String hmacEncryptionWithBase64(String text, String secretKey) {
		String encodedData = "";

		try {

			Mac sha256_HMAC = Mac.getInstance(ALGORITHM);
			SecretKeySpec secret_key = new SecretKeySpec(secretKey.getBytes(), ALGORITHM);
			sha256_HMAC.init(secret_key);
			logger.info("sha256_HMAC.doFinal(text.getBytes()) == " + sha256_HMAC.doFinal(text.getBytes()));

			encodedData = Base64.encodeBase64String(sha256_HMAC.doFinal(text.getBytes()));
			logger.info("encodedData == " + encodedData);
		} catch (Exception e) {
			System.out.println("Error");
		}
		return encodedData;
	}

	public String hmacEncryptionWithHex(String text, String secretKey) {
		String encodedData = "";

		try {
			Mac sha256_HMAC = Mac.getInstance(ALGORITHM);
			SecretKeySpec secret_key = new SecretKeySpec(secretKey.getBytes("UTF-8"), ALGORITHM);
			sha256_HMAC.init(secret_key);

			encodedData = Hex.toHexString(sha256_HMAC.doFinal(text.getBytes("UTF-8")));
			logger.info("encodedData == " + encodedData);
		} catch (Exception e) {
			System.out.println("Error");
		}
		return encodedData;
	}

	public String hmacDecryption(String text, String secretKey) {
		String encodedData = "";

		try {

			Mac sha256_HMAC = Mac.getInstance(ALGORITHM);
			SecretKeySpec secret_key = new SecretKeySpec(secretKey.getBytes(), ALGORITHM);
			sha256_HMAC.init(secret_key);

			encodedData = Base64.encodeBase64String(sha256_HMAC.doFinal(text.getBytes()));
			logger.info("encodedData == " + encodedData);
		} catch (Exception e) {
			System.out.println("Error");
		}
		return encodedData;
	}

}
