package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

@Entity
@Table(name = "verification_checks")
@Getter
@Setter
public class VerificationCheck extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "check_type", nullable = false, length = 40)
    private CheckType checkType;

    @Column(name = "result", nullable = false, length = 30)
    private String result;

    @Column(name = "score")
    private Double score;

    @Column(name = "checked_by", nullable = false)
    private UUID checkedBy;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    @Column(name = "note")
    private String note;

    @Column(name = "lookup_source", length = 500)
    private String lookupSource;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "lookup_evidence_key_enc")
    private String lookupEvidenceKey;
}
