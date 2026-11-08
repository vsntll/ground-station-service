package dev.groundstation.ingest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;

/** Checks the truncated HMAC-SHA256 tag that ends each frame body (CCSDS header + data + tag). */
public class HmacVerifier {

    public static final int TAG_SIZE = 16;

    private final SecretKeySpec key;

    public HmacVerifier(String key) {
        if (key == null || key.isEmpty()) throw new IllegalArgumentException("HMAC key must not be empty");
        this.key = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public boolean verify(byte[] body) {
        int signed = body.length - TAG_SIZE;
        byte[] expected = Arrays.copyOf(tag(body, signed), TAG_SIZE);
        byte[] actual = Arrays.copyOfRange(body, signed, body.length);
        return MessageDigest.isEqual(expected, actual); // constant-time compare
    }

    /** Full 32-byte HMAC over the first {@code len} bytes. */
    public byte[] tag(byte[] data, int len) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256"); // Mac isn't thread-safe; one per call keeps this one safe
            mac.init(key);
            mac.update(data, 0, len);
            return mac.doFinal();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }
}
