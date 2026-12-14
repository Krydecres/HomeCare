package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;

/** Append-only status transition audit for booking timeline (DD-0086, US-05-007). */
@Entity
@Table(name = "booking_status_history")
@Getter
public class BookingStatusHistory extends BaseEntity {

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "from_status", length = 20)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, length = 20)
    private String toStatus;

    @Column(name = "changed_by")
    private UUID changedBy;

    @Column(name = "reason")
    private String reason;

    protected BookingStatusHistory() {}

    public BookingStatusHistory(
            UUID id, UUID bookingId, UUID shiftId, String fromStatus, String toStatus, UUID changedBy, String reason) {
        super(id);
        this.bookingId = bookingId;
        this.shiftId = shiftId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.reason = reason;
    }
}
