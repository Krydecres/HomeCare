package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.PartnerContract;

public interface PartnerContractRepository extends JpaRepository<PartnerContract, UUID> {
    List<PartnerContract> findByPartnerOrgIdOrderByContractVersionDesc(UUID partnerOrgId);

    Optional<PartnerContract> findFirstByPartnerOrgIdOrderByContractVersionDesc(UUID partnerOrgId);
}
