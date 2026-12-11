package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Detailed price quote valid for 15 minutes (DD-0085, US-05-002). */
@Entity
@Table(name = "quotes")
@Getter
public class Quote extends BaseEntity {

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Column(name = "care_service_id", nullable = false)
    private UUID careServiceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_type", nullable = false, length = 20)
    private BookingType bookingType;

    @Column(name = "policy_version", nullable = false)
    private int policyVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "request", nullable = false, columnDefinition = "jsonb")
    private String request;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "breakdown", nullable = false, columnDefinition = "jsonb")
    private String breakdown;

    @Column(name = "total_vnd", nullable = false)
    private long totalVnd;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected Quote() {}

    public Quote(
            UUID id,
            UUID customerId,
            UUID careRecipientId,
            UUID careServiceId,
            BookingType bookingType,
            int policyVersion,
            String request,
            String breakdown,
            long totalVnd,
            Instant expiresAt) {
        super(id);
        this.customerId = customerId;
        this.careRecipientId = careRecipientId;
        this.careServiceId = careServiceId;
        this.bookingType = bookingType;
        this.policyVersion = policyVersion;
        this.request = request;
        this.breakdown = breakdown;
        this.totalVnd = totalVnd;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public void markUsed(Instant at) {
        this.usedAt = at;
    }
}
