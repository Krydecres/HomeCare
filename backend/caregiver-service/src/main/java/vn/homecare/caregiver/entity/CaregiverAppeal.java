package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

@Entity
@Table(name = "caregiver_appeals")
@Getter
@Setter
public class CaregiverAppeal extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "suspension_id", nullable = false, unique = true)
    private UUID suspensionId;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "evidence_key_enc")
    private String evidenceKey;

    @Column(name = "status", nullable = false, length = 24)
    private String status = "PENDING";

    @Column(name = "decided_by")
    private UUID decidedBy;

    @Column(name = "decided_at")
    private java.time.Instant decidedAt;

    @Column(name = "decision_note")
    private String decisionNote;
}
