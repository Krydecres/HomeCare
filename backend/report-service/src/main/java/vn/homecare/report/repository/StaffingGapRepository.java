package vn.homecare.report.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.report.entity.StaffingGap;

/** Unmet demand read model (DD-0140, US-13-002). Counters change only through the atomic {@link #increment}. */
public interface StaffingGapRepository extends JpaRepository<StaffingGap, UUID> {

    @Modifying
    @Query(value = """
                    INSERT INTO {h-schema}staffing_gaps AS t (id, gap_date, ward_code, care_service_id, time_slot, requested_shifts,
                                               unfilled_shifts, waiting_count, created_at, updated_at, version)
                    VALUES (CAST(:id AS uuid), :gapDate, :wardCode, CAST(:careServiceId AS uuid), :timeSlot, :requested, :unfilled, :waiting,
                            now(), now(), 0)
                    ON CONFLICT (gap_date, ward_code,
                                 (COALESCE(care_service_id, '00000000-0000-0000-0000-000000000000'::uuid)), time_slot)
                    DO UPDATE SET requested_shifts = t.requested_shifts + EXCLUDED.requested_shifts,
                                  unfilled_shifts = t.unfilled_shifts + EXCLUDED.unfilled_shifts,
                                  waiting_count = GREATEST(0, t.waiting_count + EXCLUDED.waiting_count),
                                  updated_at = now(), version = t.version + 1
                    """, nativeQuery = true)
    void increment(
            @Param("id") UUID id,
            @Param("gapDate") LocalDate gapDate,
            @Param("wardCode") String wardCode,
            @Param("careServiceId") UUID careServiceId,
            @Param("timeSlot") String timeSlot,
            @Param("requested") int requested,
            @Param("unfilled") int unfilled,
            @Param("waiting") int waiting);

    @Query("""
            SELECT g FROM StaffingGap g
            WHERE g.gapDate BETWEEN :from AND :to
              AND (:wardCode IS NULL OR g.wardCode = :wardCode)
              AND (:careServiceId IS NULL OR g.careServiceId = :careServiceId)
            """)
    List<StaffingGap> findInRange(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("wardCode") String wardCode,
            @Param("careServiceId") UUID careServiceId);
}
