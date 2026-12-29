package vn.homecare.dispatch.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.dispatch.entity.DispatchPreference;

public interface DispatchPreferenceRepository extends JpaRepository<DispatchPreference, UUID> {
    Optional<DispatchPreference> findByBookingId(UUID bookingId);
}
