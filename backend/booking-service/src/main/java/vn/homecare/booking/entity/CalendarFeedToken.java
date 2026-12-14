package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Revocable SHA-256 token for caregiver .ics calendar feeds (DD-0089, US-07-007). */
@Entity
@Table(name = "calendar_feed_tokens")
@Getter
public class CalendarFeedToken extends BaseEntity {

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected CalendarFeedToken() {}

    public CalendarFeedToken(UUID id, UUID caregiverId, String tokenHash) {
        super(id);
        this.caregiverId = caregiverId;
        this.tokenHash = tokenHash;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public void revoke(Instant at) {
        this.revokedAt = at;
    }
}
