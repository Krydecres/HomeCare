package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** One completed random sample per calendar quarter. */
@Entity
@Table(name = "license_recheck_runs")
@Getter
@Setter
public class LicenseRecheckRun extends CaregiverBaseEntity {
    @Column(name = "quarter_key", nullable = false, unique = true, length = 7)
    private String quarterKey;

    @Column(name = "population_size", nullable = false)
    private int populationSize;

    @Column(name = "sample_size", nullable = false)
    private int sampleSize;

    @Column(name = "run_at", nullable = false)
    private Instant runAt;
}
