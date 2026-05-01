package com.finscape.xmltransformer;

import com.finscape.commonlib.utils.DatabaseEncryption;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FstXmlTransformerApplicationTests {

    @Test
    void encryptDecryptRoundTrip() {
        DatabaseEncryption enc = new DatabaseEncryption("1234567890abcdef");
        String plain = "smoketest";
        assertEquals(plain, enc.decryptPassword(enc.encryptPassword(plain)));
    }

    @Test
    void mainClassIsAccessible() throws Exception {
        Class.forName("com.finscape.xmltransformer.FstXmlTransformerApplication");
    }
}
