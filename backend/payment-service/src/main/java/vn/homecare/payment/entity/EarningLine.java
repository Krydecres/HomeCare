package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** Per-shift earning breakdown line for caregiver & partner hospital settlement (DD-0113, US-10-003/004/015). */
@Entity
@Table(name = "earning_lines")
@Getter
public class EarningLine extends BaseEntity {

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "shift_id", nullable = false)
    private UUID shiftId;

    @Column(name = "shift_code", nullable = false, length = 12)
    private String shiftCode;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "partner_org_id")
    private UUID partnerOrgId;

    @Column(name = "partner_org_name", length = 150)
    private String partnerOrgName;

    @Column(name = "gross_vnd", nullable = false)
    private long grossVnd;

    @Column(name = "commission_vnd", nullable = false)
    private long commissionVnd;

    @Column(name = "partner_share_vnd", nullable = false)
    private long partnerShareVnd;

    @Column(name = "tax_vnd", nullable = false)
    private long taxVnd;

    @Column(name = "net_vnd", nullable = false)
    private long netVnd;

    @Column(name = "incentive_vnd", nullable = false)
    private long incentiveVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EarningStatus status;

    @Column(name = "available_at", nullable = false)
    private Instant availableAt;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    protected EarningLine() {}

    public EarningLine(
            UUID id,
            UUID walletId,
            UUID bookingId,
            UUID shiftId,
            String shiftCode,
            UUID caregiverId,
            UUID partnerOrgId,
            String partnerOrgName,
            long grossVnd,
            long commissionVnd,
            long partnerShareVnd,
            long taxVnd,
            long netVnd,
            EarningStatus status,
            Instant availableAt,
            Instant completedAt) {
        this(
                id,
                walletId,
                bookingId,
                shiftId,
                shiftCode,
                caregiverId,
                partnerOrgId,
                partnerOrgName,
                grossVnd,
                commissionVnd,
                partnerShareVnd,
                taxVnd,
                netVnd,
                0L,
                status,
                availableAt,
                completedAt);
    }

    public EarningLine(
            UUID id,
            UUID walletId,
            UUID bookingId,
            UUID shiftId,
            String shiftCode,
            UUID caregiverId,
            UUID partnerOrgId,
            String partnerOrgName,
            long grossVnd,
            long commissionVnd,
            long partnerShareVnd,
            long taxVnd,
            long netVnd,
            long incentiveVnd,
            EarningStatus status,
            Instant availableAt,
            Instant completedAt) {
        super(id);
        this.walletId = walletId;
        this.bookingId = bookingId;
        this.shiftId = shiftId;
        this.shiftCode = shiftCode;
        this.caregiverId = caregiverId;
        this.partnerOrgId = partnerOrgId;
        this.partnerOrgName = partnerOrgName;
        this.grossVnd = grossVnd;
        this.commissionVnd = commissionVnd;
        this.partnerShareVnd = partnerShareVnd;
        this.taxVnd = taxVnd;
        this.netVnd = netVnd;
        this.incentiveVnd = incentiveVnd;
        this.status = status;
        this.availableAt = availableAt;
        this.completedAt = completedAt;
    }

    public void markAvailable() {
        this.status = EarningStatus.AVAILABLE;
    }

    public void markDisputed() {
        this.status = EarningStatus.DISPUTED;
    }

    public void resolveDispute(EarningStatus nextStatus) {
        this.status = nextStatus;
    }
}
