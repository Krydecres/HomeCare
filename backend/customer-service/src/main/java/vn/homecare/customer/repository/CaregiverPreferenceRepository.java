package vn.homecare.customer.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.customer.entity.CaregiverPreference;

public interface CaregiverPreferenceRepository extends JpaRepository<CaregiverPreference, UUID> {
    List<CaregiverPreference> findByCustomerIdOrderByUpdatedAtDesc(UUID customerId);

    Optional<CaregiverPreference> findByCustomerIdAndCaregiverId(UUID customerId, UUID caregiverId);

    void deleteByCustomerIdAndCaregiverId(UUID customerId, UUID caregiverId);
}
