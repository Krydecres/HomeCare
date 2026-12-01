package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import vn.homecare.common.security.EncryptedStringConverter;

/**
 * VAPID key pair of the Web Push sender (DD-0148, US-11-001) when none is configured by env: generated once so browser
 * subscriptions stay valid across restarts. Keys are base64url (public = uncompressed P-256 point, private = scalar).
 */
@Entity
@Table(name = "vapid_key_pairs")
@Getter
public class VapidKeyPair extends BaseEntity {

    @Column(name = "public_key", nullable = false, length = 200)
    private String publicKey;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "private_key_enc", nullable = false)
    private String privateKey;

    protected VapidKeyPair() {}

    public VapidKeyPair(String publicKey, String privateKey) {
        this.publicKey = publicKey;
        this.privateKey = privateKey;
    }
}
