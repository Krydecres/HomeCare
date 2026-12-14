package vn.homecare.common.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * AES-256-GCM column encryption for sensitive data: health data, ID card numbers, phone/email (NM-0107, R-17, US-14-004).
 *
 * <p>Usage on an entity field: {@code @Convert(converter = EncryptedStringConverter.class)}. Stored format:
 * {@code v2:<keyId>:<base64(iv || ciphertext+tag)>}; values written before key ids existed ({@code v1:<base64>}) are
 * still read. Keys come from environment variables only (R-17):
 *
 * <ul>
 *   <li>{@code HOMECARE_ENCRYPTION_KEY} – current key (base64, 32 bytes), used for every new write;
 *   <li>{@code HOMECARE_SECURITY_ENCRYPTION_KEY_ID} – its id (default {@code k1});
 *   <li>{@code HOMECARE_SECURITY_PREVIOUS_ENCRYPTION_KEYS} – older keys still needed to read old rows, as
 *       {@code id=base64,id=base64}.
 * </ul>
 *
 * Key rotation: give the new key a new id, move the old one to the previous list, restart. Rows are re-encrypted with
 * the new key the next time they are saved; once no row uses an old id it can be removed (runbook DATA_BREACH.md).
 */
@Converter
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    public static final String DEFAULT_KEY_ID = "k1";
    private static final String LEGACY_PREFIX = "v1:";
    private static final String PREFIX = "v2:";
    private static final Pattern KEY_ID = Pattern.compile("[A-Za-z0-9_-]{1,16}");
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final String currentKeyId;
    private final SecretKey currentKey;
    /** Every key that may decrypt, current first. */
    private final Map<String, SecretKey> keys = new LinkedHashMap<>();

    /** Used by Hibernate, which creates converters through their constructor (JPA-compliant bean creation). */
    @Autowired
    public EncryptedStringConverter(HomecareSecurityProperties properties) {
        this(properties.encryptionKey(), properties.encryptionKeyId(), properties.previousEncryptionKeys());
    }

    public EncryptedStringConverter(String base64Key) {
        this(base64Key, null, null);
    }

    /**
     * @param base64Key current key
     * @param keyId id of the current key (null = {@value #DEFAULT_KEY_ID})
     * @param previousKeys {@code id=base64,...} of retired keys still allowed to decrypt (null/blank = none)
     */
    public EncryptedStringConverter(String base64Key, String keyId, String previousKeys) {
        this.currentKeyId = keyId == null || keyId.isBlank() ? DEFAULT_KEY_ID : checkId(keyId.trim());
        this.currentKey = base64Key == null || base64Key.isBlank() ? null : toKey(base64Key);
        if (currentKey != null) {
            keys.put(currentKeyId, currentKey);
        }
        if (previousKeys != null && !previousKeys.isBlank()) {
            for (String entry : previousKeys.split(",")) {
                String[] parts = entry.trim().split("=", 2);
                if (parts.length != 2) {
                    throw new IllegalArgumentException(
                            "HOMECARE_SECURITY_PREVIOUS_ENCRYPTION_KEYS must be id=base64,...");
                }
                keys.putIfAbsent(checkId(parts[0].trim()), toKey(parts[1]));
            }
        }
    }

    @Override
    public String convertToDatabaseColumn(String plain) {
        if (plain == null) {
            return null;
        }
        if (currentKey == null) {
            throw missingKey();
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, currentKey, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(iv.length + encrypted.length)
                    .put(iv)
                    .put(encrypted)
                    .array();
            return PREFIX + currentKeyId + ":" + Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot encrypt column value", e);
        }
    }

    @Override
    public String convertToEntityAttribute(String stored) {
        if (stored == null) {
            return null;
        }
        if (keys.isEmpty()) {
            throw missingKey();
        }
        if (stored.startsWith(PREFIX)) {
            int colon = stored.indexOf(':', PREFIX.length());
            if (colon < 0) {
                throw new IllegalStateException("Unknown encrypted column format");
            }
            SecretKey key = keys.get(stored.substring(PREFIX.length(), colon));
            if (key == null) {
                throw new IllegalStateException("No key configured for encrypted column key id");
            }
            return decrypt(stored.substring(colon + 1), key);
        }
        if (stored.startsWith(LEGACY_PREFIX)) {
            // v1 has no key id: it was written with the key in use at the time, try each configured key.
            IllegalStateException last = null;
            for (SecretKey key : keys.values()) {
                try {
                    return decrypt(stored.substring(LEGACY_PREFIX.length()), key);
                } catch (IllegalStateException e) {
                    last = e;
                }
            }
            throw last;
        }
        throw new IllegalStateException("Unknown encrypted column format");
    }

    /** Id written into new values – lets a job find rows still encrypted with an old key. */
    public String currentKeyId() {
        return currentKeyId;
    }

    private static String decrypt(String base64, SecretKey key) {
        try {
            byte[] all = Base64.getDecoder().decode(base64);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, all, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(all, IV_LENGTH, all.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Cannot decrypt column value", e);
        }
    }

    private static IllegalStateException missingKey() {
        return new IllegalStateException("homecare.security.encryption-key (HOMECARE_ENCRYPTION_KEY) is not set");
    }

    private static String checkId(String id) {
        if (!KEY_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Encryption key id must match [A-Za-z0-9_-]{1,16}");
        }
        return id;
    }

    private static SecretKey toKey(String base64Key) {
        byte[] bytes = Base64.getDecoder().decode(base64Key.trim());
        if (bytes.length != 32) {
            throw new IllegalArgumentException("HOMECARE_ENCRYPTION_KEY must be 32 bytes (base64) for AES-256");
        }
        return new SecretKeySpec(bytes, "AES");
    }
}
