package vn.homecare.caregiver.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import vn.homecare.common.security.HomecareSecurityProperties;

/** Encrypts identity images before private object storage and signs short-lived Admin read links. */
@Component
public class IdentityImageCipher {
    private static final byte[] MAGIC = "HCID2".getBytes(StandardCharsets.US_ASCII);
    private final byte[] key;
    private final String keyId;
    private final java.util.Map<String, byte[]> keys = new java.util.HashMap<>();
    private final SecureRandom random = new SecureRandom();

    public IdentityImageCipher(HomecareSecurityProperties properties) {
        this.key = Base64.getDecoder().decode(properties.encryptionKey());
        if (key.length != 32) throw new IllegalArgumentException("HOMECARE_ENCRYPTION_KEY must be 32 bytes");
        this.keyId = properties.encryptionKeyId() == null
                        || properties.encryptionKeyId().isBlank()
                ? "k1"
                : properties.encryptionKeyId();
        if (!keyId.matches("[A-Za-z0-9_-]{1,16}")) throw new IllegalArgumentException("Invalid encryption key id");
        keys.put(keyId, key);
        if (properties.previousEncryptionKeys() != null
                && !properties.previousEncryptionKeys().isBlank()) {
            for (String entry : properties.previousEncryptionKeys().split(",")) {
                String[] pair = entry.trim().split("=", 2);
                if (pair.length != 2 || !pair[0].matches("[A-Za-z0-9_-]{1,16}"))
                    throw new IllegalArgumentException("Invalid previous encryption key");
                byte[] previous = Base64.getDecoder().decode(pair[1]);
                if (previous.length != 32)
                    throw new IllegalArgumentException("Previous encryption key must be 32 bytes");
                keys.putIfAbsent(pair[0], previous);
            }
        }
    }

    public byte[] encrypt(byte[] plain) {
        try {
            byte[] iv = new byte[12];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(plain);
            byte[] id = keyId.getBytes(StandardCharsets.US_ASCII);
            return ByteBuffer.allocate(MAGIC.length + 1 + id.length + iv.length + encrypted.length)
                    .put(MAGIC)
                    .put((byte) id.length)
                    .put(id)
                    .put(iv)
                    .put(encrypted)
                    .array();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot encrypt identity image", ex);
        }
    }

    public byte[] decrypt(byte[] stored) {
        if (stored.length < MAGIC.length + 1 + 1 + 12 + 16
                || !MessageDigest.isEqual(MAGIC, java.util.Arrays.copyOf(stored, MAGIC.length))) {
            throw new IllegalArgumentException("Invalid encrypted identity image");
        }
        try {
            int idLength = Byte.toUnsignedInt(stored[MAGIC.length]);
            if (idLength < 1 || idLength > 16 || stored.length < MAGIC.length + 1 + idLength + 12 + 16)
                throw new IllegalArgumentException("Invalid encrypted identity image header");
            String storedKeyId = new String(stored, MAGIC.length + 1, idLength, StandardCharsets.US_ASCII);
            byte[] decryptionKey = keys.get(storedKeyId);
            if (decryptionKey == null) throw new IllegalArgumentException("Missing identity image decryption key");
            int ivOffset = MAGIC.length + 1 + idLength;
            byte[] iv = java.util.Arrays.copyOfRange(stored, ivOffset, ivOffset + 12);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(decryptionKey, "AES"), new GCMParameterSpec(128, iv));
            return cipher.doFinal(stored, ivOffset + iv.length, stored.length - ivOffset - iv.length);
        } catch (GeneralSecurityException ex) {
            throw new IllegalArgumentException("Invalid identity image authentication tag", ex);
        }
    }

    public String signedUrl(UUID caregiverId, UUID documentId, String side, Instant expiresAt) {
        long expiry = expiresAt.getEpochSecond();
        String signature = sign(caregiverId, documentId, side, expiry);
        return "/api/v1/admin/verifications/" + caregiverId + "/documents/" + documentId + "/image?side=" + side
                + "&expires=" + expiry + "&signature=" + signature;
    }

    public boolean validSignature(UUID caregiverId, UUID documentId, String side, long expires, String signature) {
        if (signature == null || expires <= Instant.now().getEpochSecond()) return false;
        return MessageDigest.isEqual(
                sign(caregiverId, documentId, side, expires).getBytes(StandardCharsets.US_ASCII),
                signature.getBytes(StandardCharsets.US_ASCII));
    }

    private String sign(UUID caregiverId, UUID documentId, String side, long expires) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] digest = mac.doFinal(
                    (caregiverId + ":" + documentId + ":" + side + ":" + expires).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot sign identity image link", ex);
        }
    }
}
