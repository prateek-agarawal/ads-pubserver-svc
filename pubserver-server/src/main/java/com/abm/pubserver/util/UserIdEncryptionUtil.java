package com.abm.pubserver.util;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;

@Slf4j
public class UserIdEncryptionUtil {

    private static final byte[] MY_KEY = "451cz68llhkvz145184dafl1".getBytes(); //24-byte
    private static final byte[] MY_IV = "693lc2pq".getBytes(); //8-byte
    private static final SecretKey key = new SecretKeySpec(MY_KEY, "DESede");
    private static final IvParameterSpec iv = new IvParameterSpec(MY_IV);

    public static long decrypt(String encryptedUserId) {
        final Cipher cipher;
        long decryptedUserId = 0;
        try {
            cipher = Cipher.getInstance("DESede/CBC/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, iv);
            long encryptedId = replaceFirstCharacter(encryptedUserId);
            byte[] encryptedValue = longToBytes(encryptedId);
            decryptedUserId = bytesToLong(cipher.doFinal(encryptedValue));
        } catch (Exception e) {
            log.error("Exception while decrypting userId: {} : ",encryptedUserId, e);
        }
        return decryptedUserId;
    }

    private static long replaceFirstCharacter(String encryptedUserId) {
        encryptedUserId = encryptedUserId.replace("P","");
        encryptedUserId = encryptedUserId.replace("N","-");
        return Long.valueOf(encryptedUserId);
    }

    private static byte[] longToBytes(long l) {
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
        buffer.putLong(l);
        return buffer.array();
    }

    private static long bytesToLong(final byte[] b) {
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
        buffer.put(b).flip();
        return buffer.getLong();
    }

}
