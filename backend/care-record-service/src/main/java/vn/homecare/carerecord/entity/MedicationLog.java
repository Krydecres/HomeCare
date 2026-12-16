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

/** Dùng thuốc theo y lệnh (DD-0103). */
@Entity
@Table(name = "medication_logs", schema = "care_record")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MedicationLog {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @Column(name = "prescription_id")
    private UUID prescriptionId;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "medication_name_enc", nullable = false)
    private String medicationNameEnc;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "dose_enc", nullable = false)
    private String doseEnc;

    @Column(name = "route", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private MedicationRoute route;

    @Column(name = "given_at", nullable = false)
    private Instant givenAt;

    @Column(name = "lot_number", length = 30)
    private String lotNumber;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public MedicationLog(
            UUID id,
            Visit visit,
            UUID prescriptionId,
            String medicationNameEnc,
            String doseEnc,
            MedicationRoute route,
            Instant givenAt,
            String lotNumber) {
        this.id = id;
        this.visit = visit;
        this.prescriptionId = prescriptionId;
        this.medicationNameEnc = medicationNameEnc;
        this.doseEnc = doseEnc;
        this.route = route;
        this.givenAt = givenAt;
        this.lotNumber = lotNumber;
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

    public UUID getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(UUID prescriptionId) {
        this.prescriptionId = prescriptionId;
    }

    public String getMedicationNameEnc() {
        return medicationNameEnc;
    }

    public void setMedicationNameEnc(String medicationNameEnc) {
        this.medicationNameEnc = medicationNameEnc;
    }

    public String getDoseEnc() {
        return doseEnc;
    }

    public void setDoseEnc(String doseEnc) {
        this.doseEnc = doseEnc;
    }

    public MedicationRoute getRoute() {
        return route;
    }

    public void setRoute(MedicationRoute route) {
        this.route = route;
    }

    public Instant getGivenAt() {
        return givenAt;
    }

    public void setGivenAt(Instant givenAt) {
        this.givenAt = givenAt;
    }

    public String getLotNumber() {
        return lotNumber;
    }

    public void setLotNumber(String lotNumber) {
        this.lotNumber = lotNumber;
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
