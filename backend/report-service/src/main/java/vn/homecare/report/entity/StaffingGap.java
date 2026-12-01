package vn.homecare.report.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;

/**
 * Requested vs unfilled shifts per ward × service × time slot and day (DD-0140, US-13-002). Incremented only by the
 * atomic upsert in {@code StaffingGapRepository}.
 */
@Entity
@Table(name = "staffing_gaps")
@Getter
public class StaffingGap extends BaseEntity {

    @Column(name = "gap_date", nullable = false)
    private LocalDate gapDate;

    @Column(name = "ward_code", nullable = false, length = 10)
    private String wardCode;

    @Column(name = "care_service_id")
    private UUID careServiceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "time_slot", nullable = false, length = 10)
    private TimeSlot timeSlot;

    @Column(name = "requested_shifts", nullable = false)
    private int requestedShifts;

    @Column(name = "unfilled_shifts", nullable = false)
    private int unfilledShifts;

    @Column(name = "waiting_count", nullable = false)
    private int waitingCount;

    protected StaffingGap() {}
}
