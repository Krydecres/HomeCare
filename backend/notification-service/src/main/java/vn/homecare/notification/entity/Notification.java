package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** One entry of the notification center (DD-0123, US-11-001). Title/body never contain health data. */
@Entity
@Table(name = "notifications")
@Getter
public class Notification extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 40)
    private NotificationType type;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "body", nullable = false)
    private String body;

    /** Path inside the web app, e.g. {@code /customer/bookings/<id>} (opened on click). */
    @Column(name = "deep_link", length = 255)
    private String deepLink;

    @Column(name = "source_event_id")
    private UUID sourceEventId;

    @Column(name = "read_at")
    private Instant readAt;

    protected Notification() {}

    public Notification(
            UUID accountId, NotificationType type, String title, String body, String deepLink, UUID sourceEventId) {
        this.accountId = accountId;
        this.type = type;
        this.title = title.length() > 150 ? title.substring(0, 150) : title;
        this.body = body;
        this.deepLink = deepLink;
        this.sourceEventId = sourceEventId;
    }

    public void markRead(Instant at) {
        if (readAt == null) {
            readAt = at;
        }
    }
}
