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
@Table(name = "caregiver_cancellations")
@Getter
@Setter
public class CaregiverCancellation extends CaregiverBaseEntity {
    @Column(name = "shift_id", nullable = false, unique = true)
    private UUID shiftId;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "cancelled_at", nullable = false)
    private Instant cancelledAt;

    @Column(name = "late", nullable = false)
    private boolean late;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "reason_enc", nullable = false)
    private String reason;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "evidence_key_enc")
    private String evidenceKey;

    @Column(name = "waived_at")
    private Instant waivedAt;

    @Column(name = "waived_by")
    private UUID waivedBy;
}
