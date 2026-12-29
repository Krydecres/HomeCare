package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** Individual scheduled care shift belonging to a {@link Booking} (DD-0081 → DD-0083). */
@Entity
@Table(name = "shifts")
@Getter
public class Shift extends BaseEntity {

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "shift_code", nullable = false, unique = true, length = 12)
    private String shiftCode;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ShiftStatus status;

    @Column(name = "caregiver_id")
    private UUID caregiverId;

    @Column(name = "caregiver_account_id")
    private UUID caregiverAccountId;

    @Column(name = "backup_caregiver_id")
    private UUID backupCaregiverId;

    @Column(name = "backup_caregiver_account_id")
    private UUID backupCaregiverAccountId;

    @Column(name = "price_vnd", nullable = false)
    private long priceVnd;

    @Column(name = "incentive_vnd", nullable = false)
    private long incentiveVnd;

    @Column(name = "extended_minutes", nullable = false)
    private int extendedMinutes;

    @Column(name = "reschedule_count", nullable = false)
    private int rescheduleCount;

    @Column(name = "cancelled_by", length = 20)
    private String cancelledBy;

    @Column(name = "cancel_reason")
    private String cancelReason;

    @Column(name = "hold_expires_at")
    private Instant holdExpiresAt;

    @Column(name = "reminded_24h_at")
    private Instant reminded24hAt;

    @Column(name = "reminded_2h_at")
    private Instant reminded2hAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;

    protected Shift() {}

    public Shift(
            UUID id,
            UUID bookingId,
            String shiftCode,
            Instant startAt,
            Instant endAt,
            long priceVnd,
            Instant holdExpiresAt,
            UUID createdBy) {
        super(id);
        this.bookingId = bookingId;
        this.shiftCode = shiftCode;
        this.startAt = startAt;
        this.endAt = endAt;
        this.status = ShiftStatus.SCHEDULED;
        this.priceVnd = priceVnd;
        this.holdExpiresAt = holdExpiresAt;
        this.createdBy = createdBy;
    }

    public void assignCaregiver(UUID caregiverId, UUID backupCaregiverId, UUID actorId) {
        assignCaregiver(caregiverId, caregiverId, backupCaregiverId, backupCaregiverId, actorId);
    }

    public void proposeBackup(UUID backupCaregiverId, UUID backupCaregiverAccountId) {
        if (backupCaregiverId == null || backupCaregiverAccountId == null) return;
        this.backupCaregiverId = backupCaregiverId;
        this.backupCaregiverAccountId = backupCaregiverAccountId;
    }

    public void assignCaregiver(
            UUID caregiverId,
            UUID caregiverAccountId,
            UUID backupCaregiverId,
            UUID backupCaregiverAccountId,
            UUID actorId) {
        assignCaregiver(caregiverId, caregiverAccountId, backupCaregiverId, backupCaregiverAccountId, 0L, actorId);
    }

    public void assignCaregiver(
            UUID caregiverId,
            UUID caregiverAccountId,
            UUID backupCaregiverId,
            UUID backupCaregiverAccountId,
            long incentiveVnd,
            UUID actorId) {
        this.caregiverId = caregiverId;
        this.caregiverAccountId = caregiverAccountId != null ? caregiverAccountId : caregiverId;
        this.backupCaregiverId = backupCaregiverId;
        this.backupCaregiverAccountId = backupCaregiverAccountId != null ? backupCaregiverAccountId : backupCaregiverId;
        this.incentiveVnd = Math.max(0L, incentiveVnd);
        this.status = ShiftStatus.ASSIGNED;
        this.holdExpiresAt = null;
        this.updatedBy = actorId;
    }

    public UUID effectiveCaregiverAccountId() {
        return caregiverAccountId != null ? caregiverAccountId : caregiverId;
    }

    public boolean isAssignedToAccount(UUID accountId) {
        if (accountId == null) {
            return false;
        }
        return accountId.equals(caregiverAccountId) || (caregiverAccountId == null && accountId.equals(caregiverId));
    }

    public boolean isBackupForAccount(UUID accountId) {
        if (accountId == null) {
            return false;
        }
        return accountId.equals(backupCaregiverAccountId)
                || (backupCaregiverAccountId == null && accountId.equals(backupCaregiverId));
    }

    public void updateStatus(ShiftStatus nextStatus, UUID actorId) {
        this.status = nextStatus;
        this.updatedBy = actorId;
    }

    public void cancel(String cancelledByRole, String reason, UUID actorId) {
        this.status = ShiftStatus.CANCELLED;
        this.cancelledBy = cancelledByRole;
        this.cancelReason = reason;
        this.holdExpiresAt = null;
        this.updatedBy = actorId;
    }

    public void markReminded24h(Instant at) {
        this.reminded24hAt = at;
    }

    public void markReminded2h(Instant at) {
        this.reminded2hAt = at;
    }

    public void reschedule(
            Instant newStartAt,
            Instant newEndAt,
            long newPriceVnd,
            UUID retainedCaregiverId,
            Instant newHoldExpiresAt,
            UUID actorId) {
        this.startAt = newStartAt;
        this.endAt = newEndAt;
        this.priceVnd = newPriceVnd;
        this.incentiveVnd = 0L;
        this.rescheduleCount += 1;
        if (retainedCaregiverId == null) {
            this.caregiverId = null;
            this.caregiverAccountId = null;
            this.backupCaregiverId = null;
            this.backupCaregiverAccountId = null;
            this.status = ShiftStatus.SCHEDULED;
        }
        this.holdExpiresAt = newHoldExpiresAt;
        this.reminded24hAt = null;
        this.reminded2hAt = null;
        this.updatedBy = actorId;
    }

    public void extend(int additionalMinutes, long additionalPriceVnd, UUID actorId) {
        this.endAt = this.endAt.plusSeconds(additionalMinutes * 60L);
        this.extendedMinutes += additionalMinutes;
        this.priceVnd += additionalPriceVnd;
        this.updatedBy = actorId;
    }

    public void caregiverCancel(String reason, UUID actorId) {
        this.status = ShiftStatus.REPLACED;
        this.caregiverId = null;
        this.caregiverAccountId = null;
        this.incentiveVnd = 0L;
        this.backupCaregiverId = null;
        this.backupCaregiverAccountId = null;
        this.cancelledBy = "CAREGIVER";
        this.cancelReason = reason;
        this.holdExpiresAt = null;
        this.updatedBy = actorId;
    }

    public void markReplacement(String reason) {
        this.status = ShiftStatus.REPLACED;
        this.caregiverId = null;
        this.caregiverAccountId = null;
        this.backupCaregiverId = null;
        this.backupCaregiverAccountId = null;
        this.incentiveVnd = 0L;
        this.cancelledBy = "SYSTEM";
        this.cancelReason = reason;
        this.holdExpiresAt = null;
    }
}
