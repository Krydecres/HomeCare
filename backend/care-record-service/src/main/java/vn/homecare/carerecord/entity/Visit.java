package vn.homecare.carerecord.entity;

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

/** Thực hiện 1 ca (DD-0097, DD-0098, DD-0099). */
@Entity
@Table(name = "visits", schema = "care_record")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Visit {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "shift_id", nullable = false, unique = true)
    private UUID shiftId;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "care_recipient_id")
    private UUID careRecipientId;

    @Column(name = "care_plan_version", nullable = false)
    private int carePlanVersion;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private VisitStatus status;

    @Column(name = "en_route_at")
    private Instant enRouteAt;

    @Column(name = "scheduled_start")
    private Instant scheduledStart;

    @Column(name = "checkin_at")
    private Instant checkinAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "checkin_location", columnDefinition = "jsonb")
    private String checkinLocation;

    @Column(name = "checkin_method", length = 20)
    @Enumerated(EnumType.STRING)
    private CheckInMethod checkinMethod;

    @Column(name = "face_match_score", precision = 4, scale = 3)
    private java.math.BigDecimal faceMatchScore;

    @Column(name = "late_minutes")
    private Integer lateMinutes;

    @Column(name = "checkout_at")
    private Instant checkoutAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "checkout_location", columnDefinition = "jsonb")
    private String checkoutLocation;

    @Column(name = "device_time")
    private Instant deviceTime;

    @Column(name = "idempotency_key", length = 64, unique = true)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public Visit(UUID id, UUID shiftId, UUID caregiverId, int carePlanVersion, VisitStatus status) {
        this.id = id;
        this.shiftId = shiftId;
        this.caregiverId = caregiverId;
        this.carePlanVersion = carePlanVersion;
        this.status = status;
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

    public UUID getShiftId() {
        return shiftId;
    }

    public void setShiftId(UUID shiftId) {
        this.shiftId = shiftId;
    }

    public UUID getCaregiverId() {
        return caregiverId;
    }

    public void setCaregiverId(UUID caregiverId) {
        this.caregiverId = caregiverId;
    }

    public UUID getCareRecipientId() {
        return careRecipientId;
    }

    public void setCareRecipientId(UUID careRecipientId) {
        this.careRecipientId = careRecipientId;
    }

    public int getCarePlanVersion() {
        return carePlanVersion;
    }

    public void setCarePlanVersion(int carePlanVersion) {
        this.carePlanVersion = carePlanVersion;
    }

    public VisitStatus getStatus() {
        return status;
    }

    public void setStatus(VisitStatus status) {
        this.status = status;
    }

    public Instant getEnRouteAt() {
        return enRouteAt;
    }

    public void setEnRouteAt(Instant enRouteAt) {
        this.enRouteAt = enRouteAt;
    }

    public Instant getScheduledStart() {
        return scheduledStart;
    }

    public void setScheduledStart(Instant scheduledStart) {
        this.scheduledStart = scheduledStart;
    }

    public Instant getCheckinAt() {
        return checkinAt;
    }

    public void setCheckinAt(Instant checkinAt) {
        this.checkinAt = checkinAt;
    }

    public String getCheckinLocation() {
        return checkinLocation;
    }

    public void setCheckinLocation(String checkinLocation) {
        this.checkinLocation = checkinLocation;
    }

    public CheckInMethod getCheckinMethod() {
        return checkinMethod;
    }

    public void setCheckinMethod(CheckInMethod checkinMethod) {
        this.checkinMethod = checkinMethod;
    }

    public java.math.BigDecimal getFaceMatchScore() {
        return faceMatchScore;
    }

    public void setFaceMatchScore(java.math.BigDecimal faceMatchScore) {
        this.faceMatchScore = faceMatchScore;
    }

    public Integer getLateMinutes() {
        return lateMinutes;
    }

    public void setLateMinutes(Integer lateMinutes) {
        this.lateMinutes = lateMinutes;
    }

    public Instant getCheckoutAt() {
        return checkoutAt;
    }

    public void setCheckoutAt(Instant checkoutAt) {
        this.checkoutAt = checkoutAt;
    }

    public String getCheckoutLocation() {
        return checkoutLocation;
    }

    public void setCheckoutLocation(String checkoutLocation) {
        this.checkoutLocation = checkoutLocation;
    }

    public Instant getDeviceTime() {
        return deviceTime;
    }

    public void setDeviceTime(Instant deviceTime) {
        this.deviceTime = deviceTime;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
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
