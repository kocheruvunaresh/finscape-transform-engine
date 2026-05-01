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

import jakarta.xml.bind.DatatypeConverter;

import org.springframework.stereotype.Service;

import java.security.*;

@Service
public class SHA256Encryption {
	public static void mains(String[] args) {
		System.out.print("Please enter data for which SHA256 is required:");
		String data = "au-221018114448544au-221018114448544au-2210181144485442022-10-18200531mutsa patiencesiyakurimatut10.00zwlsecret_key";

		SHA256Encryption sj = new SHA256Encryption();
		String hash = sj.getSHA256Hash(data);
		System.out.println("The SHA256 (hexadecimal encoded) hash is: " + hash);
	}

	/**
	 * Returns a hexadecimal encoded SHA-256 hash for the input String.
	 * 
	 * @param data
	 * @return
	 */
	public String getSHA256Hash(String data) {
		String result = null;
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(data.getBytes("UTF-8"));
			return bytesToHex(hash); // make it printable
		} catch (Exception ex) {
			result = data;
		}
		return result;
	}

	/**
	 * Use jakarta.xml.bind.DatatypeConverter class in JDK to convert byte array to a
	 * hexadecimal string. Note that this generates hexadecimal in upper case.
	 * 
	 * @param hash
	 * @return
	 */
	private String bytesToHex(byte[] hash) {
		return DatatypeConverter.printHexBinary(hash);
	}
}
