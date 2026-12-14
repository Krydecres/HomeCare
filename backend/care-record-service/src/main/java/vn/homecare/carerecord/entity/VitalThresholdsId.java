package vn.homecare.carerecord.entity;

import java.util.Objects;
import java.util.UUID;

/** Composite PK for vital_thresholds. */
public class VitalThresholdsId {
    private UUID careRecipientId;
    private VitalType vitalType;

    public VitalThresholdsId() {}

    public VitalThresholdsId(UUID careRecipientId, VitalType vitalType) {
        this.careRecipientId = careRecipientId;
        this.vitalType = vitalType;
    }

    public UUID getCareRecipientId() {
        return careRecipientId;
    }

    public void setCareRecipientId(UUID careRecipientId) {
        this.careRecipientId = careRecipientId;
    }

    public VitalType getVitalType() {
        return vitalType;
    }

    public void setVitalType(VitalType vitalType) {
        this.vitalType = vitalType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VitalThresholdsId that)) return false;
        return Objects.equals(careRecipientId, that.careRecipientId) && vitalType == that.vitalType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(careRecipientId, vitalType);
    }
}
