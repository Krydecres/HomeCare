package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

@Entity
@Table(name = "partner_approvers")
@Getter
@Setter
public class PartnerApprover extends CaregiverBaseEntity {
    @Column(name = "partner_org_id", nullable = false)
    private UUID partnerOrgId;

    @Column(name = "account_id")
    private UUID accountId;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "email_enc")
    private String email;

    @Column(name = "full_name", length = 160)
    private String fullName;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "invited_at", nullable = false)
    private Instant invitedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;
}
