package vn.homecare.notification.entity;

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

/** Mass notification to an audience (DD-0128, US-13-007), sent now or at {@code scheduledAt}. */
@Entity
@Table(name = "broadcasts")
@Getter
public class Broadcast extends BaseEntity {

    /** JSON {@code {"roles":[..],"wardCodes":[..],"careServiceIds":[..]}}. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "audience_filter", nullable = false)
    private String audienceFilter;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "body", nullable = false)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 12)
    private BroadcastStatus status;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "recipient_count", nullable = false)
    private int recipientCount;

    @Column(name = "sent_count", nullable = false)
    private int sentCount;

    @Column(name = "created_by")
    private UUID createdBy;

    protected Broadcast() {}

    public Broadcast(
            String audienceFilter, String title, String body, Instant scheduledAt, int recipientCount, UUID createdBy) {
        this.audienceFilter = audienceFilter;
        this.title = title;
        this.body = body;
        this.scheduledAt = scheduledAt;
        this.recipientCount = recipientCount;
        this.createdBy = createdBy;
        this.status = BroadcastStatus.SCHEDULED;
    }

    public void sent(int count, Instant at) {
        this.status = BroadcastStatus.SENT;
        this.sentCount = count;
        this.sentAt = at;
    }

    public void cancel() {
        this.status = BroadcastStatus.CANCELLED;
    }
}
