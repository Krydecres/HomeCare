package vn.homecare.carerecord.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Ngưỡng cảnh báo chỉ số sinh tồn (DD-0102). */
@Entity
@Table(name = "vital_thresholds", schema = "care_record")
@IdClass(VitalThresholdsId.class)
public class VitalThresholds {

    @Id
    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Id
    @Column(name = "vital_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private VitalType vitalType;

    @Column(name = "warn_low", precision = 6, scale = 2)
    private BigDecimal warnLow;

    @Column(name = "warn_high", precision = 6, scale = 2)
    private BigDecimal warnHigh;

    @Column(name = "danger_low", precision = 6, scale = 2)
    private BigDecimal dangerLow;

    @Column(name = "danger_high", precision = 6, scale = 2)
    private BigDecimal dangerHigh;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected VitalThresholds() {}

    public VitalThresholds(
            UUID careRecipientId,
            VitalType vitalType,
            BigDecimal warnLow,
            BigDecimal warnHigh,
            BigDecimal dangerLow,
            BigDecimal dangerHigh) {
        this.careRecipientId = careRecipientId;
        this.vitalType = vitalType;
        this.warnLow = warnLow;
        this.warnHigh = warnHigh;
        this.dangerLow = dangerLow;
        this.dangerHigh = dangerHigh;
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

    public VitalType getVitalType() {
        return vitalType;
    }

    public void setVitalType(VitalType vitalType) {
        this.vitalType = vitalType;
    }

    public BigDecimal getWarnLow() {
        return warnLow;
    }

    public void setWarnLow(BigDecimal warnLow) {
        this.warnLow = warnLow;
    }

    public BigDecimal getWarnHigh() {
        return warnHigh;
    }

    public void setWarnHigh(BigDecimal warnHigh) {
        this.warnHigh = warnHigh;
    }

    public BigDecimal getDangerLow() {
        return dangerLow;
    }

    public void setDangerLow(BigDecimal dangerLow) {
        this.dangerLow = dangerLow;
    }

    public BigDecimal getDangerHigh() {
        return dangerHigh;
    }

    public void setDangerHigh(BigDecimal dangerHigh) {
        this.dangerHigh = dangerHigh;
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
