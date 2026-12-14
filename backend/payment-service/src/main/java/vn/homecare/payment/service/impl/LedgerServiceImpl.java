package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.dto.response.LedgerPosting;
import vn.homecare.payment.entity.LedgerEntry;
import vn.homecare.payment.repository.LedgerEntryRepository;
import vn.homecare.payment.service.LedgerService;

/** Append-only double-entry ledger recorder (DD-0111, US-10-003). */
@Service
public class LedgerServiceImpl implements LedgerService {

    private final LedgerEntryRepository ledgerRepository;
    private final Clock clock;

    public LedgerServiceImpl(LedgerEntryRepository ledgerRepository, Clock clock) {
        this.ledgerRepository = ledgerRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public UUID recordJournal(String refType, UUID refId, String description, List<LedgerPosting> postings) {
        if (postings == null || postings.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "EMPTY_LEDGER_JOURNAL", "Bút toán không được rỗng.");
        }
        long totalDebit = 0L;
        long totalCredit = 0L;
        for (LedgerPosting posting : postings) {
            if (posting.debitVnd() < 0 || posting.creditVnd() < 0) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST, "NEGATIVE_LEDGER_AMOUNT", "Số tiền bút toán không được âm.");
            }
            totalDebit += posting.debitVnd();
            totalCredit += posting.creditVnd();
        }
        if (totalDebit == 0 || totalDebit != totalCredit) {
            throw new BusinessException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "LEDGER_IMBALANCED",
                    "Tổng Nợ (" + totalDebit + ") phải bằng Tổng Có (" + totalCredit + ").");
        }

        Instant now = Instant.now(clock);
        UUID journalId = UuidV7.next(now);
        for (LedgerPosting posting : postings) {
            if (posting.debitVnd() == 0 && posting.creditVnd() == 0) {
                continue;
            }
            ledgerRepository.save(new LedgerEntry(
                    UuidV7.next(now),
                    journalId,
                    posting.accountCode(),
                    posting.debitVnd(),
                    posting.creditVnd(),
                    refType,
                    refId,
                    description));
        }
        return journalId;
    }
}
