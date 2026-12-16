package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.RoleChangeRequest;

public interface RoleChangeRequestRepository extends JpaRepository<RoleChangeRequest, UUID> {
    List<RoleChangeRequest> findByCaregiverIdOrderByCreatedAtDesc(UUID caregiverId);

    List<RoleChangeRequest> findByTargetPartnerOrgIdAndStatusOrderByCreatedAtAsc(UUID partnerOrgId, String status);

    List<RoleChangeRequest> findByTargetPartnerOrgIdAndStatusInOrderByCreatedAtAsc(
            UUID partnerOrgId, List<String> statuses);

    Optional<RoleChangeRequest> findFirstByCaregiverIdAndStatusIn(UUID caregiverId, List<String> statuses);
}
