package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;

/** Append-only double-entry ledger line (DD-0111, US-10-003). Sum(debit) == Sum(credit) per journalId. */
@Entity
@Table(name = "ledger_entries")
@Getter
public class LedgerEntry extends BaseEntity {

    @Column(name = "journal_id", nullable = false)
    private UUID journalId;

    @Column(name = "account_code", nullable = false, length = 40)
    private String accountCode;

    @Column(name = "debit_vnd", nullable = false)
    private long debitVnd;

    @Column(name = "credit_vnd", nullable = false)
    private long creditVnd;

    @Column(name = "ref_type", nullable = false, length = 30)
    private String refType;

    @Column(name = "ref_id", nullable = false)
    private UUID refId;

    @Column(name = "description")
    private String description;

    protected LedgerEntry() {}

    public LedgerEntry(
            UUID id,
            UUID journalId,
            String accountCode,
            long debitVnd,
            long creditVnd,
            String refType,
            UUID refId,
            String description) {
        super(id);
        this.journalId = journalId;
        this.accountCode = accountCode;
        this.debitVnd = debitVnd;
        this.creditVnd = creditVnd;
        this.refType = refType;
        this.refId = refId;
        this.description = description;
    }
}
