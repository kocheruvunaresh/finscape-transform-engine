package com.finscape.commonlib.utils;

import java.util.Collections;
import java.util.Objects;

public class TextUtils {
	
	/**
	 * @param input              <code>ex: abcdefghijklmno</code>
	 * @param maskedStringlength Length of the result string after masking.
	 *                           <code>ex: 10</code>
	 * @param maskStartIndex     start index of the masking (included).
	 *                           <code>ex: 0</code>
	 * @param maskEndIndex       end index of the masking (included).
	 *                           <code>ex: 4</code>
	 * @param maskCharacter      any character. <code>ex: *</code>
	 * @return masked string. <code>ex: *****klmno</code>
	 */
	public String maskString(String input, int maskedStringlength, int maskStartIndex, int maskEndIndex,
			String maskCharacter) {
		if (Objects.isNull(input) || maskedStringlength > input.length() || (maskStartIndex > (input.length() - 1))
				|| (maskEndIndex > (input.length() - 1)) || ((maskEndIndex - maskStartIndex) > maskedStringlength)
				|| (maskEndIndex < maskStartIndex) || maskStartIndex < 0 || maskEndIndex < 0)
			throw new IllegalArgumentException();
		input = input.substring(((input.length() - maskedStringlength) + maskEndIndex + 1), input.length());
		return String.join("", Collections.nCopies((maskEndIndex + 1), maskCharacter)).concat(input);
	}

}
