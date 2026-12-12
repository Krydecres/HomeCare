package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** Delivery of one notification on one channel, with retries (DD-0125, US-11-007). */
@Entity
@Table(name = "delivery_attempts")
@Getter
public class DeliveryAttempt extends BaseEntity {

    public static final int MAX_ATTEMPTS = 3;

    @Column(name = "notification_id", nullable = false)
    private UUID notificationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 10)
    private DeliveryChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private DeliveryStatus status;

    @Column(name = "attempt", nullable = false)
    private short attempt;

    @Column(name = "error_code", length = 40)
    private String errorCode;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected DeliveryAttempt() {}

    public static DeliveryAttempt queued(UUID notificationId, DeliveryChannel channel, Instant at) {
        DeliveryAttempt a = new DeliveryAttempt();
        a.notificationId = notificationId;
        a.channel = channel;
        a.status = DeliveryStatus.QUEUED;
        a.nextAttemptAt = at;
        return a;
    }

    public static DeliveryAttempt done(
            UUID notificationId, DeliveryChannel channel, DeliveryStatus status, Instant at) {
        DeliveryAttempt a = new DeliveryAttempt();
        a.notificationId = notificationId;
        a.channel = channel;
        a.status = status;
        a.attempt = 1;
        a.sentAt = status == DeliveryStatus.SENT ? at : null;
        return a;
    }

    public void succeeded(Instant at) {
        attempt++;
        status = DeliveryStatus.SENT;
        sentAt = at;
        nextAttemptAt = null;
        errorCode = null;
    }

    /** Backoff 1 min, 5 min; after {@link #MAX_ATTEMPTS} tries the attempt is FAILED (alert in the log). */
    public void failed(String code, Instant at) {
        attempt++;
        errorCode = code == null ? null : code.substring(0, Math.min(40, code.length()));
        if (attempt >= MAX_ATTEMPTS) {
            status = DeliveryStatus.FAILED;
            nextAttemptAt = null;
        } else {
            nextAttemptAt = at.plus(attempt == 1 ? Duration.ofMinutes(1) : Duration.ofMinutes(5));
        }
    }

    /** Nothing to deliver to (no subscription / contact) – not an error. */
    public void skipped(String reason) {
        status = DeliveryStatus.SKIPPED;
        errorCode = reason;
        nextAttemptAt = null;
    }
}
