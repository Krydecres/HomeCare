package vn.homecare.incident.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Kiểm tra an toàn khi không liên lạc được (DD-0137). */
@Entity
@Table(name = "welfare_checks", schema = "incident")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WelfareCheck {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "status", nullable = false, length = 15)
    @Enumerated(EnumType.STRING)
    private WelfareCheckStatus status;

    @Column(name = "assignee_id")
    private UUID assigneeId;

    @Column(name = "result_note")
    private String resultNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public WelfareCheck(
            UUID id,
            UUID careRecipientId,
            String reason,
            WelfareCheckStatus status,
            UUID assigneeId,
            String resultNote) {
        this.id = id;
        this.careRecipientId = careRecipientId;
        this.reason = reason;
        this.status = status;
        this.assigneeId = assigneeId;
        this.resultNote = resultNote;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCareRecipientId() {
        return careRecipientId;
    }

    public void setCareRecipientId(UUID careRecipientId) {
        this.careRecipientId = careRecipientId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public WelfareCheckStatus getStatus() {
        return status;
    }

    public void setStatus(WelfareCheckStatus status) {
        this.status = status;
    }

    public UUID getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(UUID assigneeId) {
        this.assigneeId = assigneeId;
    }

    public String getResultNote() {
        return resultNote;
    }

    public void setResultNote(String resultNote) {
        this.resultNote = resultNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
