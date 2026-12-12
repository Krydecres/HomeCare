package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;

/**
 * Versioned template per code + channel + language (DD-0126, US-11-005). Rows are never edited: saving creates the next
 * {@code templateVersion}, the highest one is used.
 */
@Entity
@Table(name = "notification_templates")
@Getter
public class NotificationTemplate extends BaseEntity {

    @Column(name = "template_code", nullable = false, length = 50)
    private String templateCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 10)
    private DeliveryChannel channel;

    @Column(name = "language", nullable = false, length = 5)
    private String language;

    @Column(name = "title_template", nullable = false, length = 200)
    private String titleTemplate;

    @Column(name = "body_template", nullable = false)
    private String bodyTemplate;

    @Column(name = "template_version", nullable = false)
    private int templateVersion;

    @Column(name = "created_by")
    private UUID createdBy;

    protected NotificationTemplate() {}

    @SuppressWarnings("java:S107")
    public NotificationTemplate(
            String templateCode,
            DeliveryChannel channel,
            String language,
            String titleTemplate,
            String bodyTemplate,
            int templateVersion,
            UUID createdBy) {
        this.templateCode = templateCode;
        this.channel = channel;
        this.language = language;
        this.titleTemplate = titleTemplate;
        this.bodyTemplate = bodyTemplate;
        this.templateVersion = templateVersion;
        this.createdBy = createdBy;
    }
}
