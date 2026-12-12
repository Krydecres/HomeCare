package vn.homecare.payment.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.payment.dto.response.LedgerPosting;

/** Double-entry append-only ledger recorder; enforces debit == credit on every journal (DD-0111, US-10-003). */
public interface LedgerService {

    UUID recordJournal(String refType, UUID refId, String description, List<LedgerPosting> postings);
}
