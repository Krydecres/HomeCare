package vn.homecare.payment.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.homecare.payment.entity.PayoutBatch;

public interface PayoutBatchRepository extends JpaRepository<PayoutBatch, UUID> {

    @Query(value = "SELECT nextval('payment.payout_batch_seq')", nativeQuery = true)
    long nextBatchSequence();
}
