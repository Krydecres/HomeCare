package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;

/** On/off switch of one notification type for one account (DD-0124). Missing row = enabled. */
@Entity
@Table(name = "notification_preferences")
@Getter
public class NotificationPreference extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 40)
    private NotificationType type;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    protected NotificationPreference() {}

    public NotificationPreference(UUID accountId, NotificationType type, boolean enabled) {
        this.accountId = accountId;
        this.type = type;
        this.enabled = enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
