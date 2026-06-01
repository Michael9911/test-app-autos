package com.pa_ya.middleware.test;

import com.pa_ya.middleware.config.EncryptionConfig;
import org.jasypt.encryption.pbe.StandardPBEStringEncryptor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringBootTest
@SpringJUnitConfig(classes = {EncryptionConfig.class})
public class EncryptionTest {

    @Autowired
    private StandardPBEStringEncryptor encryptor;

    @Test
    public void testEncryption() {
        String original = "testData";
        String encrypted = encryptor.encrypt(original);
        String decrypted = encryptor.decrypt(encrypted);

        assertEquals(original, decrypted);
    }

    @Test
    public void testAlgorithm() {
        assertEquals("PBEWithHmacSHA512AndAES_256", encryptor.getAlgorithm());
    }
}