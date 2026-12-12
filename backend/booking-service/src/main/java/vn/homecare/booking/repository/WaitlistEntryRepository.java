package vn.homecare.booking.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.booking.entity.WaitlistEntry;
import vn.homecare.booking.entity.WaitlistStatus;

public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, UUID> {

    List<WaitlistEntry> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    List<WaitlistEntry> findByCareServiceIdAndStatusInAndDesiredToAfter(
            UUID careServiceId, Collection<WaitlistStatus> statuses, Instant after);
}
