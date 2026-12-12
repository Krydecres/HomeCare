package vn.homecare.booking.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.booking.entity.RecurrenceRule;

public interface RecurrenceRuleRepository extends JpaRepository<RecurrenceRule, UUID> {

    Optional<RecurrenceRule> findByBookingId(UUID bookingId);
}
