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
package com.finscape.commonlib.utils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AESEncryption {
	
    private static Logger logger = LoggerFactory.getLogger( AESEncryption.class );

	public static final String AES_KEY = "20E38214tC181205";
	private static final String ALGORITHM = "AES";

	private byte[] key;

	public AESEncryption(byte[] key) {
		this.key = key;
	}

	/**
	 * Encrypts the given plain text.
	 *
	 * @param plainText The plain text to encrypt.
	 */
	public byte[] encrypt(byte[] plainText) throws Exception {
		SecretKeySpec secretKey = new SecretKeySpec(key, ALGORITHM);
		Cipher cipher = Cipher.getInstance(ALGORITHM);
		cipher.init(Cipher.ENCRYPT_MODE, secretKey);

		return cipher.doFinal(plainText);
	}

	/**
	 * Decrypts the given byte array.
	 *
	 * @param cipherText The data to decrypt.
	 */

	public byte[] decrypt(byte[] cipherText) throws Exception {
		SecretKeySpec secretKey = new SecretKeySpec(key, ALGORITHM);
		Cipher cipher = Cipher.getInstance(ALGORITHM);
		cipher.init(Cipher.DECRYPT_MODE, secretKey);

		return cipher.doFinal(cipherText);
	}

	/**
	 * Test method
	 */

	public static void maina(String[] args) throws Exception {

		String text = "{\"surname\":\"Nareshsurname\",\"name\":\"name\"}";
		String encryptText = encryptText(text);
		decodeText(encryptText);
	}

	public static String decodeText(String encodedCaptcha) throws Exception {

		String decodeText = null;
		try {
			byte[] encryptionKey = AES_KEY.getBytes(StandardCharsets.UTF_8);
			AESEncryption advancedEncryptionStandard = new AESEncryption(encryptionKey);
			byte[] rawEncryptedPassword = Base64.getDecoder().decode(encodedCaptcha);
			byte[] decryptedCipherText = advancedEncryptionStandard.decrypt(rawEncryptedPassword);
			decodeText = new String(decryptedCipherText);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return decodeText;
	}
	
	public static String encodeText(String encodedCaptcha) throws Exception {

		String encodedText = "";
		try {

			byte[] encryptionKey = AES_KEY.getBytes(StandardCharsets.UTF_8);
			byte[] plainText = encodedCaptcha.getBytes(StandardCharsets.UTF_8);
			AESEncryption advancedEncryptionStandard = new AESEncryption(encryptionKey);
			byte[] cipherText = advancedEncryptionStandard.encrypt(plainText);
			encodedText = Base64.getEncoder().encodeToString(cipherText);
		} catch (Exception e) {
			logger.error("Error at encodedText" + e.getMessage());
		}
		return encodedText;
	}

	/**
	 * encryptData method
	 */

	public static String encryptData(String text, String key) throws Exception {

		String encodedData = "";
		try {

			byte[] encryptionKey = key.getBytes(StandardCharsets.UTF_8);
			byte[] plainText = text.getBytes(StandardCharsets.UTF_8);
			AESEncryption advancedEncryptionStandard = new AESEncryption(encryptionKey);
			byte[] cipherText = advancedEncryptionStandard.encrypt(plainText);
			encodedData = Base64.getEncoder().encodeToString(cipherText);
		} catch (Exception e) {
			logger.error("Error at encryptData" + e.getMessage());
		}
		return encodedData;
	}
	
	public static String encryptText(String text) throws Exception {

		String encodedText = "";
		try {

			byte[] encryptionKey = AES_KEY.getBytes(StandardCharsets.UTF_8);
			byte[] plainText = text.getBytes(StandardCharsets.UTF_8);
			AESEncryption advancedEncryptionStandard = new AESEncryption(encryptionKey);
			byte[] cipherText = advancedEncryptionStandard.encrypt(plainText);
			encodedText = Base64.getEncoder().encodeToString(cipherText);
			
			System.out.println("encodedText data : " + encodedText);
		} catch (Exception e) {
			logger.error("Error at encodedText" + e.getMessage());
		}
		return encodedText;
	}

}
