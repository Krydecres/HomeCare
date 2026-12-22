package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "caregiver_test_sessions")
@Getter
@Setter
public class CaregiverTestSession extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "test_code", nullable = false, length = 80)
    private String testCode;

    @Column(name = "test_version", nullable = false)
    private int testVersion;

    @Column(name = "question_ids", nullable = false, columnDefinition = "text[]")
    private String[] questionIds;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;
}
