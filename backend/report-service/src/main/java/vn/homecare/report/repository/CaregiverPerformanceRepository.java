package vn.homecare.report.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.report.entity.CaregiverPerformance;

/** Per-caregiver counters (DD-0144, US-13-005). Writes are atomic upserts, safe under concurrent consumers. */
public interface CaregiverPerformanceRepository extends JpaRepository<CaregiverPerformance, UUID> {

    /** Adds the deltas to the caregiver's counters (creates the row on first event). */
    @Modifying
    @Query(value = """
                    INSERT INTO {h-schema}caregiver_performances AS t (caregiver_id, completed_shifts, cancelled_shifts, no_show_count,
                                                        rating_sum, rating_count, incident_count, last_shift_at,
                                                        created_at, updated_at, version)
                    VALUES (CAST(:caregiverId AS uuid), :completed, :cancelled, :noShow, :ratingSum, :ratingCount, :incidents,
                            CAST(:lastShiftAt AS timestamptz), now(), now(), 0)
                    ON CONFLICT (caregiver_id) DO UPDATE SET
                        completed_shifts = t.completed_shifts + EXCLUDED.completed_shifts,
                        cancelled_shifts = t.cancelled_shifts + EXCLUDED.cancelled_shifts,
                        no_show_count = t.no_show_count + EXCLUDED.no_show_count,
                        rating_sum = t.rating_sum + EXCLUDED.rating_sum,
                        rating_count = t.rating_count + EXCLUDED.rating_count,
                        incident_count = t.incident_count + EXCLUDED.incident_count,
                        last_shift_at = GREATEST(t.last_shift_at, EXCLUDED.last_shift_at),
                        updated_at = now(), version = t.version + 1
                    """, nativeQuery = true)
    void increment(
            @Param("caregiverId") UUID caregiverId,
            @Param("completed") int completed,
            @Param("cancelled") int cancelled,
            @Param("noShow") int noShow,
            @Param("ratingSum") int ratingSum,
            @Param("ratingCount") int ratingCount,
            @Param("incidents") int incidents,
            @Param("lastShiftAt") Instant lastShiftAt);

    /** caregiver.verified / caregiver.suspended: ward, level and active flag (null keeps the old value). */
    @Modifying
    @Query(value = """
                    INSERT INTO {h-schema}caregiver_performances AS t (caregiver_id, ward_code, caregiver_level, active,
                                                        created_at, updated_at, version)
                    VALUES (CAST(:caregiverId AS uuid), CAST(:wardCode AS varchar), CAST(:level AS varchar), :active, now(), now(), 0)
                    ON CONFLICT (caregiver_id) DO UPDATE SET
                        ward_code = COALESCE(EXCLUDED.ward_code, t.ward_code),
                        caregiver_level = COALESCE(EXCLUDED.caregiver_level, t.caregiver_level),
                        active = EXCLUDED.active,
                        updated_at = now(), version = t.version + 1
                    """, nativeQuery = true)
    void upsertProfile(
            @Param("caregiverId") UUID caregiverId,
            @Param("wardCode") String wardCode,
            @Param("level") String level,
            @Param("active") boolean active);

    @Query("""
            SELECT p FROM CaregiverPerformance p
            WHERE (:wardCode IS NULL OR p.wardCode = :wardCode)
              AND (:level IS NULL OR p.caregiverLevel = :level)
              AND p.active = true
            ORDER BY p.completedShifts DESC
            """)
    List<CaregiverPerformance> search(@Param("wardCode") String wardCode, @Param("level") String level, Limit limit);

    @Query("""
            SELECT COUNT(p) FROM CaregiverPerformance p
            WHERE p.active = true AND (:wardCode IS NULL OR p.wardCode = :wardCode)
            """)
    long countActive(@Param("wardCode") String wardCode);

    /** Rows: [String wardCode, Long activeCaregivers]. */
    @Query("""
            SELECT p.wardCode, COUNT(p) FROM CaregiverPerformance p
            WHERE p.active = true AND p.wardCode IS NOT NULL
            GROUP BY p.wardCode
            """)
    List<Object[]> countActiveByWard();
}
