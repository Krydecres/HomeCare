package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** Waitlist entry created when no caregivers are available for the requested slot (DD-0087, US-05-006). */
@Entity
@Table(name = "waitlist_entries")
@Getter
public class WaitlistEntry extends BaseEntity {

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Column(name = "care_service_id", nullable = false)
    private UUID careServiceId;

    @Column(name = "desired_from", nullable = false)
    private Instant desiredFrom;

    @Column(name = "desired_to", nullable = false)
    private Instant desiredTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private WaitlistStatus status;

    @Column(name = "preferred_ward_code", length = 10)
    private String preferredWardCode;

    @Column(name = "relax_gender_preference", nullable = false)
    private boolean relaxGenderPreference;

    @Column(name = "accept_new_caregiver", nullable = false)
    private boolean acceptNewCaregiver;

    @Column(name = "offer_expires_at")
    private Instant offerExpiresAt;

    @Column(name = "notes")
    private String notes;

    protected WaitlistEntry() {}

    public WaitlistEntry(
            UUID id,
            UUID customerId,
            UUID careRecipientId,
            UUID careServiceId,
            Instant desiredFrom,
            Instant desiredTo,
            String preferredWardCode,
            boolean relaxGenderPreference,
            boolean acceptNewCaregiver,
            String notes) {
        super(id);
        this.customerId = customerId;
        this.careRecipientId = careRecipientId;
        this.careServiceId = careServiceId;
        this.desiredFrom = desiredFrom;
        this.desiredTo = desiredTo;
        this.status = WaitlistStatus.WAITING;
        this.preferredWardCode = preferredWardCode;
        this.relaxGenderPreference = relaxGenderPreference;
        this.acceptNewCaregiver = acceptNewCaregiver;
        this.notes = notes;
    }

    public void markOffered(Instant offerExpiresAt) {
        this.status = WaitlistStatus.OFFERED;
        this.offerExpiresAt = offerExpiresAt;
    }

    public void markExpired() {
        this.status = WaitlistStatus.EXPIRED;
    }

    public void cancel() {
        this.status = WaitlistStatus.CANCELLED;
    }
}
