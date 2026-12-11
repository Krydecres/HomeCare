package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;

/** Gateway reconciliation discrepancy or partner hospital settlement dispute (DD-0119, US-10-008, US-10-015). */
@Entity
@Table(name = "reconciliation_exceptions")
@Getter
public class ReconciliationException extends BaseEntity {

    @Column(name = "run_date", nullable = false)
    private LocalDate runDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 15)
    private ExceptionSource source;

    @Column(name = "exception_type", nullable = false, length = 40)
    private String exceptionType;

    @Column(name = "external_ref", nullable = false, length = 64)
    private String externalRef;

    @Column(name = "diff_vnd", nullable = false)
    private long diffVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 15)
    private ExceptionStatus status;

    @Column(name = "assignee_id")
    private UUID assigneeId;

    @Column(name = "resolution_note")
    private String resolutionNote;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected ReconciliationException() {}

    public ReconciliationException(
            UUID id,
            LocalDate runDate,
            ExceptionSource source,
            String exceptionType,
            String externalRef,
            long diffVnd) {
        super(id);
        this.runDate = runDate;
        this.source = source;
        this.exceptionType = exceptionType;
        this.externalRef = externalRef;
        this.diffVnd = diffVnd;
        this.status = ExceptionStatus.OPEN;
    }

    public void resolve(UUID assigneeId, String resolutionNote, Instant resolvedAt) {
        this.assigneeId = assigneeId;
        this.resolutionNote = resolutionNote;
        this.resolvedAt = resolvedAt;
        this.status = ExceptionStatus.RESOLVED;
    }
}
