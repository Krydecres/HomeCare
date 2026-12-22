package vn.homecare.carerecord.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Kế hoạch chăm sóc có version (DD-0095). */
@Entity
@Table(name = "care_plans", schema = "care_record")
@IdClass(CarePlanId.class)
public class CarePlan {

    @Id
    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Id
    @Column(name = "plan_version", nullable = false)
    private int planVersion;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private CarePlanStatus status;

    @Column(name = "approved_by_customer_at")
    private Instant approvedByCustomerAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected CarePlan() {}

    public CarePlan(UUID careRecipientId, int planVersion, CarePlanStatus status, Instant approvedByCustomerAt) {
        this.careRecipientId = careRecipientId;
        this.planVersion = planVersion;
        this.status = status;
        this.approvedByCustomerAt = approvedByCustomerAt;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public UUID getCareRecipientId() {
        return careRecipientId;
    }

    public void setCareRecipientId(UUID careRecipientId) {
        this.careRecipientId = careRecipientId;
    }

    public int getPlanVersion() {
        return planVersion;
    }

    public void setPlanVersion(int planVersion) {
        this.planVersion = planVersion;
    }

    public CarePlanStatus getStatus() {
        return status;
    }

    public void setStatus(CarePlanStatus status) {
        this.status = status;
    }

    public Instant getApprovedByCustomerAt() {
        return approvedByCustomerAt;
    }

    public void setApprovedByCustomerAt(Instant approvedByCustomerAt) {
        this.approvedByCustomerAt = approvedByCustomerAt;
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
