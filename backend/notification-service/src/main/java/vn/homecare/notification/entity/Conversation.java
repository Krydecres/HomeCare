package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/**
 * Chat of one shift between the customer and the caregiver (DD-0127, US-11-003). Opened when the shift is matched,
 * read-only from {@code closedAt} (24 h after the shift ends).
 */
@Entity
@Table(name = "conversations")
@Getter
public class Conversation extends BaseEntity {

    @Column(name = "shift_id", nullable = false, unique = true)
    private UUID shiftId;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(name = "customer_account_id", nullable = false)
    private UUID customerAccountId;

    @Column(name = "caregiver_account_id", nullable = false)
    private UUID caregiverAccountId;

    @Column(name = "shift_start_at")
    private Instant shiftStartAt;

    @Column(name = "shift_end_at")
    private Instant shiftEndAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected Conversation() {}

    public Conversation(UUID shiftId, UUID bookingId, UUID customerAccountId, UUID caregiverAccountId) {
        this.shiftId = shiftId;
        this.bookingId = bookingId;
        this.customerAccountId = customerAccountId;
        this.caregiverAccountId = caregiverAccountId;
    }

    /** A new caregiver took the shift (replacement): the chat follows the shift. */
    public void assign(UUID customer, UUID caregiver) {
        this.customerAccountId = customer;
        this.caregiverAccountId = caregiver;
    }

    public void schedule(Instant start, Instant end) {
        if (start != null) {
            this.shiftStartAt = start;
        }
        if (end != null) {
            this.shiftEndAt = end;
        }
    }

    public void closeAt(Instant at) {
        this.closedAt = at;
    }

    public boolean isParticipant(UUID accountId) {
        return accountId != null && (accountId.equals(customerAccountId) || accountId.equals(caregiverAccountId));
    }

    public boolean isOpen(Instant now) {
        return closedAt == null || now.isBefore(closedAt);
    }

    public UUID otherParticipant(UUID accountId) {
        return accountId.equals(customerAccountId) ? caregiverAccountId : customerAccountId;
    }
}
