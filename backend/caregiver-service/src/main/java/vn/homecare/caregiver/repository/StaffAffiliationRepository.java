package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.StaffAffiliation;

public interface StaffAffiliationRepository extends JpaRepository<StaffAffiliation, UUID> {
    Optional<StaffAffiliation> findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(UUID caregiverId, String status);

    List<StaffAffiliation> findByPartnerOrgIdAndStatusOrderByCreatedAtDesc(UUID partnerOrgId, String status);

    List<StaffAffiliation> findByPartnerOrgIdOrderByCreatedAtDesc(UUID partnerOrgId);

    long countByCaregiverIdAndStatus(UUID caregiverId, String status);
}
