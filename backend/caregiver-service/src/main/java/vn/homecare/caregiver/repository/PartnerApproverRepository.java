package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.PartnerApprover;

public interface PartnerApproverRepository extends JpaRepository<PartnerApprover, UUID> {
    List<PartnerApprover> findByPartnerOrgIdAndActiveTrue(UUID partnerOrgId);

    Optional<PartnerApprover> findByPartnerOrgIdAndAccountIdAndActiveTrue(UUID partnerOrgId, UUID accountId);

    long countByPartnerOrgIdAndActiveTrue(UUID partnerOrgId);
}
