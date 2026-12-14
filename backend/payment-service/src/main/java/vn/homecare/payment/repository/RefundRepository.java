package vn.homecare.payment.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.payment.entity.Refund;
import vn.homecare.payment.entity.RefundStatus;

public interface RefundRepository extends JpaRepository<Refund, UUID> {

    List<Refund> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);

    List<Refund> findByStatus(RefundStatus status);
}
