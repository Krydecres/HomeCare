package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;

/** RFC 5545 recurrence rule attached to a recurring booking (DD-0084, US-05-003). */
@Entity
@Table(name = "recurrence_rules")
@Getter
public class RecurrenceRule extends BaseEntity {

    @Column(name = "booking_id", nullable = false, unique = true)
    private UUID bookingId;

    @Column(name = "rrule", nullable = false, length = 255)
    private String rrule;

    @Column(name = "until_date", nullable = false)
    private LocalDate untilDate;

    protected RecurrenceRule() {}

    public RecurrenceRule(UUID id, UUID bookingId, String rrule, LocalDate untilDate) {
        super(id);
        this.bookingId = bookingId;
        this.rrule = rrule;
        this.untilDate = untilDate;
    }
}
