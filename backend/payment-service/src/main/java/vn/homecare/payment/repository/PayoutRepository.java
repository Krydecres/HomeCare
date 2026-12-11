package vn.homecare.payment.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.payment.entity.Payout;
import vn.homecare.payment.entity.PayoutStatus;

public interface PayoutRepository extends JpaRepository<Payout, UUID> {

    long countByWalletIdAndRequestedAtBetween(UUID walletId, Instant from, Instant to);

    List<Payout> findByBatchId(UUID batchId);

    @Query("""
            SELECT p FROM Payout p
            WHERE (:statusesEmpty = true OR p.status IN :statuses)
            """)
    Page<Payout> searchPayouts(
            @Param("statusesEmpty") boolean statusesEmpty,
            @Param("statuses") Collection<PayoutStatus> statuses,
            Pageable pageable);
}
