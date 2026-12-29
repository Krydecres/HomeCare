package vn.homecare.caregiver.security;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.common.security.HomecareSecurityProperties;

class IdentityImageCipherTest {
    private final IdentityImageCipher cipher = new IdentityImageCipher(new HomecareSecurityProperties(
            null, Base64.getEncoder().encodeToString(new byte[32]), "k1", null, null, null));

    @Test
    void encryptsImageAndRejectsTampering() {
        byte[] image = new byte[] {1, 2, 3, 4};
        byte[] encrypted = cipher.encrypt(image);
        assertFalse(java.util.Arrays.equals(image, encrypted));
        assertArrayEquals(image, cipher.decrypt(encrypted));
        encrypted[encrypted.length - 1] ^= 1;
        assertThrows(IllegalArgumentException.class, () -> cipher.decrypt(encrypted));
    }

    @Test
    void signedLinkExpiresAndCannotBeUsedForAnotherDocument() {
        UUID caregiverId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        long expires = Instant.now().plusSeconds(600).getEpochSecond();
        String url = cipher.signedUrl(caregiverId, documentId, "front", Instant.ofEpochSecond(expires));
        String signature = url.substring(url.indexOf("signature=") + 10);
        assertTrue(cipher.validSignature(caregiverId, documentId, "front", expires, signature));
        assertFalse(cipher.validSignature(caregiverId, UUID.randomUUID(), "front", expires, signature));
        assertFalse(cipher.validSignature(caregiverId, documentId, "back", expires, signature));
        assertFalse(cipher.validSignature(
                caregiverId, documentId, "front", Instant.now().minusSeconds(1).getEpochSecond(), signature));
    }
}
