package com.abm.pubserver.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class UserIdEncryptionUtilTest {

    @Test
    public void basicEncryptionTest1() {
        basicEncryptionTest(123456l);
    }

    @Test
    public void basicEncryptionTest2() {
        basicEncryptionTest(1234564353l);
    }

    @Test
    public void basicEncryptionTest3() {
        basicEncryptionTest(10836894257l);
    }

    private void basicEncryptionTest(long userId) {
        String encryptedText = UserIdEncryptionUtil.encryptUserId(userId);
        assertNotNull(encryptedText);
        long decryptedText = UserIdEncryptionUtil.decrypt(encryptedText);
        assertEquals(userId, decryptedText);
    }

}
