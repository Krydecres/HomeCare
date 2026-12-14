package vn.homecare.payment.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.entity.PaymentPurpose;
import vn.homecare.payment.entity.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByGatewayTxnRef(String gatewayTxnRef);

    List<Payment> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);

    boolean existsByBookingIdAndPaymentPurposeAndStatusIn(
            UUID bookingId, PaymentPurpose purpose, Collection<PaymentStatus> statuses);

    @Query("""
            SELECT p FROM Payment p
            WHERE p.customerId = :customerId
              AND (:statusesEmpty = true OR p.status IN :statuses)
            """)
    Page<Payment> searchByCustomer(
            @Param("customerId") UUID customerId,
            @Param("statusesEmpty") boolean statusesEmpty,
            @Param("statuses") Collection<PaymentStatus> statuses,
            Pageable pageable);

    List<Payment> findByStatusAndCreatedAtBetween(PaymentStatus status, Instant from, Instant to);
}
