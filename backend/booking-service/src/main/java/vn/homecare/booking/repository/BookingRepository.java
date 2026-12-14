package vn.homecare.booking.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    @Query(value = "SELECT nextval('booking.booking_code_seq')", nativeQuery = true)
    long nextBookingCodeSequence();

    @Query("""
            SELECT b FROM Booking b
            WHERE (:customerId IS NULL OR b.customerId = :customerId)
              AND (:careRecipientId IS NULL OR b.careRecipientId = :careRecipientId)
              AND (:statusesEmpty = true OR b.status IN :statuses)
            """)
    Page<Booking> searchBookings(
            @Param("customerId") UUID customerId,
            @Param("careRecipientId") UUID careRecipientId,
            @Param("statusesEmpty") boolean statusesEmpty,
            @Param("statuses") Collection<BookingStatus> statuses,
            Pageable pageable);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.status = vn.homecare.booking.entity.BookingStatus.PENDING_PAYMENT
              AND b.paymentExpiresAt IS NOT NULL
              AND b.paymentExpiresAt <= :now
            """)
    List<Booking> findExpiredPendingPayment(@Param("now") Instant now);

    boolean existsByCustomerIdAndStatusIn(UUID customerId, Collection<BookingStatus> statuses);

    List<Booking> findByCustomerId(UUID customerId);
}
