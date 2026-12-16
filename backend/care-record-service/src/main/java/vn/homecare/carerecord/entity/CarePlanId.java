package vn.homecare.carerecord.entity;

import java.util.Objects;
import java.util.UUID;

/** Composite PK for care_plans. */
public class CarePlanId {
    private UUID careRecipientId;
    private int planVersion;

    public CarePlanId() {}

    public CarePlanId(UUID careRecipientId, int planVersion) {
        this.careRecipientId = careRecipientId;
        this.planVersion = planVersion;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CarePlanId that)) return false;
        return planVersion == that.planVersion && Objects.equals(careRecipientId, that.careRecipientId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(careRecipientId, planVersion);
    }
}
