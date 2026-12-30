package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.homecare.common.security.EncryptedStringConverter;

/** Care booking order (DD-0077 → DD-0080, EP05). */
@Entity
@Table(name = "bookings")
@Getter
public class Booking extends BaseEntity {

    @Column(name = "booking_code", nullable = false, unique = true, length = 12)
    private String bookingCode;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Column(name = "care_service_id", nullable = false)
    private UUID careServiceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_type", nullable = false, length = 20)
    private BookingType bookingType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BookingStatus status;

    @Column(name = "policy_version", nullable = false)
    private int policyVersion;

    @Column(name = "quote_id")
    private UUID quoteId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "quote_breakdown", nullable = false, columnDefinition = "jsonb")
    private String quoteBreakdown;

    @Column(name = "total_vnd", nullable = false)
    private long totalVnd;

    @Column(name = "promotion_code", length = 30)
    private String promotionCode;

    @Column(name = "ward_code", nullable = false, length = 10)
    private String wardCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "location_snapshot_enc", nullable = false)
    private String locationSnapshot;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "notes_enc")
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 10)
    private BookingChannel channel;

    @Column(name = "selected_caregiver_id")
    private UUID selectedCaregiverId;

    @Column(name = "accept_backup_caregiver", nullable = false)
    private boolean acceptBackupCaregiver;

    public void setAcceptBackupCaregiver(boolean acceptBackupCaregiver) {
        this.acceptBackupCaregiver = acceptBackupCaregiver;
    }

    @Column(name = "requires_medical_order", nullable = false)
    private boolean requiresMedicalOrder;

    @Column(name = "night_rest_available", nullable = false)
    private boolean nightRestAvailable;

    @Column(name = "payment_expires_at")
    private Instant paymentExpiresAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;

    protected Booking() {}

    public Booking(
            UUID id,
            String bookingCode,
            UUID customerId,
            UUID careRecipientId,
            UUID careServiceId,
            BookingType bookingType,
            int policyVersion,
            UUID quoteId,
            String quoteBreakdown,
            long totalVnd,
            String promotionCode,
            String wardCode,
            String locationSnapshot,
            String notes,
            BookingChannel channel,
            UUID selectedCaregiverId,
            boolean requiresMedicalOrder,
            Instant paymentExpiresAt,
            UUID createdBy) {
        super(id);
        this.bookingCode = bookingCode;
        this.customerId = customerId;
        this.careRecipientId = careRecipientId;
        this.careServiceId = careServiceId;
        this.bookingType = bookingType;
        this.status = BookingStatus.PENDING_PAYMENT;
        this.policyVersion = policyVersion;
        this.quoteId = quoteId;
        this.quoteBreakdown = quoteBreakdown;
        this.totalVnd = totalVnd;
        this.promotionCode = promotionCode;
        this.wardCode = wardCode;
        this.locationSnapshot = locationSnapshot;
        this.notes = notes;
        this.channel = channel;
        this.selectedCaregiverId = selectedCaregiverId;
        this.requiresMedicalOrder = requiresMedicalOrder;
        this.paymentExpiresAt = paymentExpiresAt;
        this.createdBy = createdBy;
    }

    public void transitionTo(BookingStatus nextStatus, UUID actorId) {
        this.status = nextStatus;
        this.updatedBy = actorId;
        if (nextStatus != BookingStatus.PENDING_PAYMENT) {
            this.paymentExpiresAt = null;
        }
    }

    public void anonymizeNotes() {
        this.notes = null;
        this.locationSnapshot = "[deleted]";
    }

    public void setNightRestAvailable(boolean nightRestAvailable) {
        this.nightRestAvailable = nightRestAvailable;
    }

    public void adjustTotalVnd(long newTotalVnd, UUID actorId) {
        this.totalVnd = Math.max(0L, newTotalVnd);
        this.updatedBy = actorId;
    }
}
