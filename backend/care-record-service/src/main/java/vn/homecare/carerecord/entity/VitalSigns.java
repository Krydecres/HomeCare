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

/** Chỉ số sinh tồn (DD-0101). */
@Entity
@Table(name = "vital_signs", schema = "care_record")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VitalSigns {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Column(name = "vital_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private VitalType vitalType;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "value_enc", nullable = false)
    private String valueEnc;

    @Column(name = "unit", nullable = false, length = 10)
    private String unit;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    @Column(name = "alert_level", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private AlertLevel alertLevel;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public VitalSigns(
            UUID id,
            Visit visit,
            UUID careRecipientId,
            VitalType vitalType,
            String valueEnc,
            String unit,
            Instant measuredAt,
            AlertLevel alertLevel) {
        this.id = id;
        this.visit = visit;
        this.careRecipientId = careRecipientId;
        this.vitalType = vitalType;
        this.valueEnc = valueEnc;
        this.unit = unit;
        this.measuredAt = measuredAt;
        this.alertLevel = alertLevel;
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

    public String getValueEnc() {
        return valueEnc;
    }

    public void setValueEnc(String valueEnc) {
        this.valueEnc = valueEnc;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Instant getMeasuredAt() {
        return measuredAt;
    }

    public void setMeasuredAt(Instant measuredAt) {
        this.measuredAt = measuredAt;
    }

    public AlertLevel getAlertLevel() {
        return alertLevel;
    }

    public void setAlertLevel(AlertLevel alertLevel) {
        this.alertLevel = alertLevel;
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
