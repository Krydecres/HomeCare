package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.homecare.common.security.EncryptedStringConverter;

/** Family co-management guardianship and pending invitation (DD-0039, DD-0040, US-02-006). */
@Entity
@Table(name = "guardianships")
@Getter
@Setter
@NoArgsConstructor
public class Guardianship extends CustomerBaseEntity {

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Column(name = "customer_id")
    private UUID customerId;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "invited_phone_enc")
    private String invitedPhone;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "invited_phone_hash", length = 64)
    private String invitedPhoneHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "guardian_role", length = 20, nullable = false)
    private GuardianRole guardianRole = GuardianRole.VIEWER;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "invite_token_hash", length = 64, unique = true)
    private String inviteTokenHash;

    @Column(name = "invited_at", nullable = false)
    private Instant invitedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "notify_shifts", nullable = false)
    private boolean notifyShifts = true;
}
