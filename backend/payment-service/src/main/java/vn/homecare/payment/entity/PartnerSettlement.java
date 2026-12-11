package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Monthly partner hospital settlement summary (DD-0120, US-10-015). */
@Entity
@Table(name = "partner_settlements")
@Getter
public class PartnerSettlement extends BaseEntity {

    @Column(name = "partner_org_id", nullable = false)
    private UUID partnerOrgId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "period", nullable = false, length = 7)
    private String period;

    @Column(name = "total_shifts", nullable = false)
    private int totalShifts;

    @Column(name = "share_vnd", nullable = false)
    private long shareVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 15)
    private SettlementStatus status;

    @Column(name = "confirmed_by")
    private UUID confirmedBy;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    protected PartnerSettlement() {}

    public PartnerSettlement(UUID id, UUID partnerOrgId, String period, int totalShifts, long shareVnd) {
        super(id);
        this.partnerOrgId = partnerOrgId;
        this.period = period;
        this.totalShifts = totalShifts;
        this.shareVnd = shareVnd;
        this.status = SettlementStatus.OPEN;
    }

    public void addShiftShare(long addedShareVnd) {
        this.totalShifts += 1;
        this.shareVnd += addedShareVnd;
    }

    public void confirm(UUID confirmedBy, Instant confirmedAt) {
        this.confirmedBy = confirmedBy;
        this.confirmedAt = confirmedAt;
        this.status = SettlementStatus.CONFIRMED;
    }

    public void markDisputed() {
        this.status = SettlementStatus.DISPUTED;
    }

    public void markPaid() {
        this.status = SettlementStatus.PAID;
    }
}
