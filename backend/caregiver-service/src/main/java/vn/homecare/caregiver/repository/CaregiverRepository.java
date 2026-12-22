package vn.homecare.caregiver.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.Caregiver;

public interface CaregiverRepository extends JpaRepository<Caregiver, UUID> {
    Optional<Caregiver> findByAccountId(UUID accountId);

    boolean existsByIdentityNumberHash(String identityNumberHash);

    long countByPartnerOrgIdAndStatus(UUID partnerOrgId, vn.homecare.caregiver.entity.CaregiverStatus status);

    java.util.List<Caregiver> findByPartnerOrgIdAndStatus(
            UUID partnerOrgId, vn.homecare.caregiver.entity.CaregiverStatus status);
}
