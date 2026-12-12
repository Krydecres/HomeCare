package vn.homecare.payment.dto.response;

/** Single debit or credit line passed to {@code LedgerService}; sum(debit) must equal sum(credit). */
public record LedgerPosting(String accountCode, long debitVnd, long creditVnd) {

    public static LedgerPosting debit(String accountCode, long amountVnd) {
        return new LedgerPosting(accountCode, amountVnd, 0L);
    }

    public static LedgerPosting credit(String accountCode, long amountVnd) {
        return new LedgerPosting(accountCode, 0L, amountVnd);
    }
}
