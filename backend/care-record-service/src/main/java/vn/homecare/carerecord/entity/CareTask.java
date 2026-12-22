package vn.homecare.carerecord.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Nhiệm vụ trong care plan (DD-0096). */
@Entity
@Table(name = "care_tasks", schema = "care_record")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CareTask {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "care_plan_id", nullable = false)
    private UUID carePlanId;

    @Column(name = "care_plan_version", nullable = false)
    private int carePlanVersion;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "scheduled_time", nullable = false)
    private java.time.LocalTime scheduledTime;

    @Column(name = "required", nullable = false)
    private boolean required;

    @Column(name = "instructions", length = 1000)
    private String instructions;

    @Column(name = "requires_medical", nullable = false)
    private boolean requiresMedical;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public CareTask(
            UUID id,
            UUID carePlanId,
            int carePlanVersion,
            String name,
            java.time.LocalTime scheduledTime,
            boolean required,
            String instructions,
            boolean requiresMedical) {
        this.id = id;
        this.carePlanId = carePlanId;
        this.carePlanVersion = carePlanVersion;
        this.name = name;
        this.scheduledTime = scheduledTime;
        this.required = required;
        this.instructions = instructions;
        this.requiresMedical = requiresMedical;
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

    public UUID getCarePlanId() {
        return carePlanId;
    }

    public void setCarePlanId(UUID carePlanId) {
        this.carePlanId = carePlanId;
    }

    public int getCarePlanVersion() {
        return carePlanVersion;
    }

    public void setCarePlanVersion(int carePlanVersion) {
        this.carePlanVersion = carePlanVersion;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public java.time.LocalTime getScheduledTime() {
        return scheduledTime;
    }

    public void setScheduledTime(java.time.LocalTime scheduledTime) {
        this.scheduledTime = scheduledTime;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public boolean isRequiresMedical() {
        return requiresMedical;
    }

    public void setRequiresMedical(boolean requiresMedical) {
        this.requiresMedical = requiresMedical;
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
