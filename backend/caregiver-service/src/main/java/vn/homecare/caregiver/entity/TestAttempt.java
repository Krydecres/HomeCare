package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "test_attempts")
@Getter
@Setter
public class TestAttempt extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "test_code", nullable = false, length = 80)
    private String testCode;

    @Column(name = "score", nullable = false)
    private double score;

    @Column(name = "passed", nullable = false)
    private boolean passed;

    @Column(name = "taken_at", nullable = false)
    private Instant takenAt;
}
