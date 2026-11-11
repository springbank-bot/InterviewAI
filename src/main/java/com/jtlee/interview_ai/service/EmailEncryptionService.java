package com.jtlee.interview_ai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

@Service
public class EmailEncryptionService {
    private static final String PREFIX = "enc:v1:";
    private final SecretKeySpec encryptionKey;
    private final SecretKeySpec lookupKey;
    private final SecureRandom random = new SecureRandom();

    public EmailEncryptionService(@Value("${security.email-encryption-key}") String encodedKey) {
        try {
            byte[] master = Base64.getDecoder().decode(encodedKey);
            if (master.length != 32) throw new IllegalArgumentException();
            Mac derive = Mac.getInstance("HmacSHA256");
            derive.init(new SecretKeySpec(master, "HmacSHA256"));
            encryptionKey = new SecretKeySpec(derive.doFinal("email-encryption-v1".getBytes(StandardCharsets.UTF_8)), "AES");
            lookupKey = new SecretKeySpec(derive.doFinal("email-lookup-v1".getBytes(StandardCharsets.UTF_8)), "HmacSHA256");
        } catch (Exception exception) {
            throw new IllegalStateException("EMAIL_ENCRYPTION_KEY 必须是 Base64 编码的 32 字节随机密钥", exception);
        }
    }

    public String normalize(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isEncrypted(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    public String encrypt(String email) {
        String value = normalize(email);
        if (value == null) return null;
        try {
            byte[] nonce = new byte[12];
            random.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(128, nonce));
            cipher.updateAAD(PREFIX.getBytes(StandardCharsets.UTF_8));
            byte[] ciphertext = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            Base64.Encoder encoder = Base64.getEncoder();
            return PREFIX + encoder.encodeToString(nonce) + ":" + encoder.encodeToString(ciphertext);
        } catch (Exception exception) {
            throw new IllegalStateException("邮箱加密失败", exception);
        }
    }

    public String decrypt(String stored) {
        if (stored == null || stored.isBlank()) return null;
        if (!isEncrypted(stored)) throw new IllegalStateException("邮箱尚未完成加密迁移");
        try {
            String[] parts = stored.substring(PREFIX.length()).split(":", -1);
            if (parts.length != 2) throw new IllegalArgumentException();
            byte[] nonce = Base64.getDecoder().decode(parts[0]);
            if (nonce.length != 12) throw new IllegalArgumentException();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(128, nonce));
            cipher.updateAAD(PREFIX.getBytes(StandardCharsets.UTF_8));
            return new String(cipher.doFinal(Base64.getDecoder().decode(parts[1])), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("邮箱解密失败，请检查加密密钥是否正确", exception);
        }
    }

    public String lookupHash(String email) {
        String normalized = normalize(email);
        if (normalized == null) return null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(lookupKey);
            return java.util.HexFormat.of().formatHex(mac.doFinal(normalized.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("邮箱查询摘要计算失败", exception);
        }
    }
}
