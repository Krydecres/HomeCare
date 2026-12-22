package vn.homecare.carerecord.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import vn.homecare.common.security.EncryptedStringConverter;

/** Checklist trong ca (DD-0100). */
@Entity
@Table(name = "task_logs", schema = "care_record")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TaskLog {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @Column(name = "care_task_id", nullable = false)
    private UUID careTaskId;

    @Column(name = "result", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private TaskResult result;

    @Column(name = "done_at", nullable = false)
    private Instant doneAt;

    @Column(name = "reason", length = 40)
    private String reason;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "note_enc")
    private String noteEnc;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public TaskLog(
            UUID id, Visit visit, UUID careTaskId, TaskResult result, Instant doneAt, String reason, String noteEnc) {
        this.id = id;
        this.visit = visit;
        this.careTaskId = careTaskId;
        this.result = result;
        this.doneAt = doneAt;
        this.reason = reason;
        this.noteEnc = noteEnc;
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

    public Visit getVisit() {
        return visit;
    }

    public void setVisit(Visit visit) {
        this.visit = visit;
    }

    public UUID getCareTaskId() {
        return careTaskId;
    }

    public void setCareTaskId(UUID careTaskId) {
        this.careTaskId = careTaskId;
    }

    public TaskResult getResult() {
        return result;
    }

    public void setResult(TaskResult result) {
        this.result = result;
    }

    public Instant getDoneAt() {
        return doneAt;
    }

    public void setDoneAt(Instant doneAt) {
        this.doneAt = doneAt;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getNoteEnc() {
        return noteEnc;
    }

    public void setNoteEnc(String noteEnc) {
        this.noteEnc = noteEnc;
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
