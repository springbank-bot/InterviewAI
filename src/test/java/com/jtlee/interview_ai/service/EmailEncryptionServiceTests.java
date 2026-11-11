package com.jtlee.interview_ai.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EmailEncryptionServiceTests {
    private final EmailEncryptionService encryption = new EmailEncryptionService(
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");

    @Test void roundTripUsesRandomNonceAndNormalizedLookup() {
        String first = encryption.encrypt(" Test@Example.com ");
        String second = encryption.encrypt("test@example.com");
        assertNotEquals(first, second);
        assertFalse(first.contains("example.com"));
        assertEquals("test@example.com", encryption.decrypt(first));
        assertEquals(encryption.lookupHash(" Test@Example.com "), encryption.lookupHash("test@example.com"));
        assertEquals(64, encryption.lookupHash("test@example.com").length());
        assertNull(encryption.encrypt(" "));
        assertNull(encryption.lookupHash(null));
    }

    @Test void tamperingWrongKeyAndPlaintextAreRejected() {
        String stored = encryption.encrypt("test@example.com");
        String[] parts = stored.split(":");
        byte[] ciphertext = java.util.Base64.getDecoder().decode(parts[3]);
        ciphertext[0] ^= 1;
        String tampered = "enc:v1:" + parts[2] + ":" + java.util.Base64.getEncoder().encodeToString(ciphertext);
        assertThrows(IllegalStateException.class, () -> encryption.decrypt(tampered));
        EmailEncryptionService wrongKey = new EmailEncryptionService(
                "QUFBQUFBQUFBQUFBQUFBQUFBQUFBQUFBQUFBQUFBQUE=");
        assertThrows(IllegalStateException.class, () -> wrongKey.decrypt(stored));
        assertThrows(IllegalStateException.class, () -> encryption.decrypt("test@example.com"));
        assertThrows(IllegalStateException.class, () -> new EmailEncryptionService("short"));
    }
}
