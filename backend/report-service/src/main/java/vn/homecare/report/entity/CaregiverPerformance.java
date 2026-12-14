package vn.homecare.report.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/**
 * Counters per caregiver for the performance report (DD-0144, US-13-005). Rows are created/incremented by atomic upserts
 * in {@code CaregiverPerformanceRepository}; ids and counters only, no personal data.
 */
@Entity
@Table(name = "caregiver_performances")
@Getter
public class CaregiverPerformance {

    @Id
    @Column(name = "caregiver_id", nullable = false, updatable = false)
    private UUID caregiverId;

    @Column(name = "ward_code", length = 10)
    private String wardCode;

    @Column(name = "caregiver_level", length = 5)
    private String caregiverLevel;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "completed_shifts", nullable = false)
    private int completedShifts;

    @Column(name = "cancelled_shifts", nullable = false)
    private int cancelledShifts;

    @Column(name = "no_show_count", nullable = false)
    private int noShowCount;

    @Column(name = "rating_sum", nullable = false)
    private int ratingSum;

    @Column(name = "rating_count", nullable = false)
    private int ratingCount;

    @Column(name = "incident_count", nullable = false)
    private int incidentCount;

    @Column(name = "last_shift_at")
    private Instant lastShiftAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected CaregiverPerformance() {}

    /** For tests and the mapper: a row with the given counters. */
    public static CaregiverPerformance of(
            UUID caregiverId, int completed, int cancelled, int noShow, int ratingSum, int ratingCount, int incidents) {
        CaregiverPerformance p = new CaregiverPerformance();
        p.caregiverId = caregiverId;
        p.active = true;
        p.completedShifts = completed;
        p.cancelledShifts = cancelled;
        p.noShowCount = noShow;
        p.ratingSum = ratingSum;
        p.ratingCount = ratingCount;
        p.incidentCount = incidents;
        return p;
    }

    /** Average stars 0..5 (0 when never rated), one decimal. */
    public double averageRating() {
        return ratingCount == 0 ? 0 : Math.round((double) ratingSum / ratingCount * 10) / 10.0;
    }

    /**
     * Ranking score 0..100: 60% rating, 25% reliability (completed vs. no-show/cancelled), 15% safety (incidents). A
     * reporting convention for sorting only – pay and levels are decided by caregiver-service (US-03-012).
     */
    public double score() {
        int handled = completedShifts + cancelledShifts + noShowCount;
        double reliability = handled == 0 ? 1 : (double) completedShifts / handled;
        double safety = completedShifts == 0 ? 1 : Math.max(0, 1 - (double) incidentCount / completedShifts);
        double rating = ratingCount == 0 ? 0.8 : (double) ratingSum / ratingCount / 5;
        return Math.round((rating * 60 + reliability * 25 + safety * 15) * 10) / 10.0;
    }
}
