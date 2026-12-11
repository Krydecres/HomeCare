package vn.homecare.payment.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.payment.entity.LedgerEntry;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {

    List<LedgerEntry> findByJournalIdOrderByCreatedAtAsc(UUID journalId);

    List<LedgerEntry> findByRefTypeAndRefId(String refType, UUID refId);

    @Query("""
            SELECT COALESCE(SUM(e.creditVnd) - SUM(e.debitVnd), 0)
            FROM LedgerEntry e
            WHERE e.accountCode = :accountCode
              AND e.createdAt >= :from
              AND e.createdAt <= :to
            """)
    long netCreditBalanceForAccount(
            @Param("accountCode") String accountCode, @Param("from") Instant from, @Param("to") Instant to);
}
