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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sự cố / SOS (DD-0133, DD-0134). */
@Entity
@Table(name = "incidents", schema = "incident")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Incident {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "incident_code", nullable = false, length = 12, unique = true)
    private String incidentCode;

    @Column(name = "incident_type", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private IncidentType incidentType;

    @Column(name = "priority", nullable = false, length = 2)
    @Enumerated(EnumType.STRING)
    private IncidentPriority priority;

    @Column(name = "status", nullable = false, length = 15)
    @Enumerated(EnumType.STRING)
    private IncidentStatus status;

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "care_recipient_id")
    private UUID careRecipientId;

    @Column(name = "reporter_account_id", nullable = false)
    private UUID reporterAccountId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "location", columnDefinition = "jsonb")
    private String location;

    @Column(name = "silent", nullable = false)
    private boolean silent;

    @Column(name = "at_hospital", nullable = false)
    private boolean atHospital;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public Incident(
            UUID id,
            String incidentCode,
            IncidentType incidentType,
            IncidentPriority priority,
            IncidentStatus status,
            UUID reporterAccountId) {
        this.id = id;
        this.incidentCode = incidentCode;
        this.incidentType = incidentType;
        this.priority = priority;
        this.status = status;
        this.reporterAccountId = reporterAccountId;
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

    public String getIncidentCode() {
        return incidentCode;
    }

    public void setIncidentCode(String incidentCode) {
        this.incidentCode = incidentCode;
    }

    public IncidentType getIncidentType() {
        return incidentType;
    }

    public void setIncidentType(IncidentType incidentType) {
        this.incidentType = incidentType;
    }

    public IncidentPriority getPriority() {
        return priority;
    }

    public void setPriority(IncidentPriority priority) {
        this.priority = priority;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public UUID getShiftId() {
        return shiftId;
    }

    public void setShiftId(UUID shiftId) {
        this.shiftId = shiftId;
    }

    public UUID getCareRecipientId() {
        return careRecipientId;
    }

    public void setCareRecipientId(UUID careRecipientId) {
        this.careRecipientId = careRecipientId;
    }

    public UUID getReporterAccountId() {
        return reporterAccountId;
    }

    public void setReporterAccountId(UUID reporterAccountId) {
        this.reporterAccountId = reporterAccountId;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public boolean isSilent() {
        return silent;
    }

    public void setSilent(boolean silent) {
        this.silent = silent;
    }

    public boolean isAtHospital() {
        return atHospital;
    }

    public void setAtHospital(boolean atHospital) {
        this.atHospital = atHospital;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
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
