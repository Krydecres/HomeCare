package vn.homecare.review.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Projection of completed shifts from {@code shift.completed} events for 7-day / 72h window checks. */
@Entity
@Table(name = "completed_shifts")
@Getter
@Setter
@NoArgsConstructor
public class CompletedShift extends ReviewBaseEntity {

    @Column(name = "shift_id", nullable = false, unique = true)
    private UUID shiftId;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(name = "customer_account_id")
    private UUID customerAccountId;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "caregiver_account_id")
    private UUID caregiverAccountId;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    @Column(name = "ward_code", length = 10)
    private String wardCode;
}
