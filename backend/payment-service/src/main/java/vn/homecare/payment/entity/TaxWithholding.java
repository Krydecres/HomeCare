package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Monthly PIT tax withholding summary per caregiver (DD-0121, US-10-013, OQ-016). */
@Entity
@Table(name = "tax_withholdings")
@Getter
public class TaxWithholding extends BaseEntity {

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "period", nullable = false, length = 7)
    private String period;

    @Column(name = "taxable_vnd", nullable = false)
    private long taxableVnd;

    @Column(name = "withheld_vnd", nullable = false)
    private long withheldVnd;

    protected TaxWithholding() {}

    public TaxWithholding(UUID id, UUID caregiverId, String period, long taxableVnd, long withheldVnd) {
        super(id);
        this.caregiverId = caregiverId;
        this.period = period;
        this.taxableVnd = taxableVnd;
        this.withheldVnd = withheldVnd;
    }

    public void accumulate(long addedTaxableVnd, long addedWithheldVnd) {
        this.taxableVnd += addedTaxableVnd;
        this.withheldVnd += addedWithheldVnd;
    }
}
