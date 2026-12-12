package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import vn.homecare.common.security.EncryptedStringConverter;

/** One chat message (DD-0127). Content is stored already masked and encrypted; photos live in the private bucket. */
@Entity
@Table(name = "messages")
@Getter
public class Message extends BaseEntity {

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "sender_account_id", nullable = false)
    private UUID senderAccountId;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "content_enc")
    private String content;

    @Column(name = "attachment_key", length = 200)
    private String attachmentKey;

    /** True when contact details were hidden (shows the "không giao dịch ngoài nền tảng" warning). */
    @Column(name = "masked", nullable = false)
    private boolean masked;

    protected Message() {}

    public Message(UUID conversationId, UUID senderAccountId, String content, String attachmentKey, boolean masked) {
        this.conversationId = conversationId;
        this.senderAccountId = senderAccountId;
        this.content = content;
        this.attachmentKey = attachmentKey;
        this.masked = masked;
    }
}
