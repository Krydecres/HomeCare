package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * One-time link (24 h) sent by SMS to an emergency contact who has no app (DD-0146, US-11-006). Only the token hash is
 * stored; the page shows the minimum: what happened and the hotline.
 */
@Entity
@Table(name = "emergency_links")
@Getter
public class EmergencyLink extends BaseEntity {

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "reason", nullable = false, length = 30)
    private String reason;

    @Column(name = "care_recipient_id")
    private UUID careRecipientId;

    @Column(name = "message", nullable = false, length = 300)
    private String message;

    @Column(name = "hotline", nullable = false, length = 20)
    private String hotline;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected EmergencyLink() {}

    public EmergencyLink(
            String tokenHash, String reason, UUID careRecipientId, String message, String hotline, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.reason = reason;
        this.careRecipientId = careRecipientId;
        this.message = message;
        this.hotline = hotline;
        this.expiresAt = expiresAt;
    }

    public boolean usable(Instant now) {
        return usedAt == null && now.isBefore(expiresAt);
    }

    public void use(Instant at) {
        usedAt = at;
    }
}
