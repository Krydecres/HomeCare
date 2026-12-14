package vn.homecare.report.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * One row of the central audit log (DD-0138, US-13-004). Built from event {@code audit.recorded}; append-only (DB
 * trigger + {@link Immutable}): nobody, not even ADMIN, can change or delete it. Holds ids and verbs only, never personal
 * or health data (R-17).
 */
@Entity
@Immutable
@Table(name = "audit_logs")
@Getter
public class AuditLog extends BaseEntity {

    @Column(name = "event_id", nullable = false, unique = true, updatable = false)
    private UUID eventId;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    /** Null when the actor is not an account (e.g. {@code system} jobs). */
    @Column(name = "actor_account_id", updatable = false)
    private UUID actorAccountId;

    @Column(name = "actor_ref", nullable = false, updatable = false, length = 64)
    private String actorRef;

    @Column(name = "actor_role", updatable = false, length = 120)
    private String actorRole;

    @Column(name = "action", nullable = false, updatable = false, length = 60)
    private String action;

    @Column(name = "resource_type", nullable = false, updatable = false, length = 40)
    private String resourceType;

    @Column(name = "resource_id", updatable = false)
    private UUID resourceId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ip_hash", updatable = false, length = 64)
    private String ipHash;

    @Column(name = "correlation_id", updatable = false, length = 64)
    private String correlationId;

    @Column(name = "producer", nullable = false, updatable = false, length = 40)
    private String producer;

    @Column(name = "reason", updatable = false)
    private String reason;

    protected AuditLog() {}

    /** Built only by AuditLogServiceImpl from one {@code audit.recorded} envelope. */
    public static AuditLog of(UUID eventId, Instant occurredAt, String actorRef, String actorRole, String producer) {
        AuditLog log = new AuditLog();
        log.eventId = eventId;
        log.occurredAt = occurredAt;
        log.actorRef = actorRef;
        log.actorAccountId = parseUuid(actorRef);
        log.actorRole = actorRole;
        log.producer = producer;
        return log;
    }

    public AuditLog on(String action, String resourceType, UUID resourceId) {
        this.action = action;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        return this;
    }

    public AuditLog context(String ipHash, String correlationId, String reason) {
        this.ipHash = ipHash;
        this.correlationId = correlationId;
        this.reason = reason;
        return this;
    }

    private static UUID parseUuid(String value) {
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException notAnAccount) {
            return null;
        }
    }
}
