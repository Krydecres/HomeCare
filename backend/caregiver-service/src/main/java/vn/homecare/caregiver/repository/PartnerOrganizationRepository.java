package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.PartnerOrgStatus;
import vn.homecare.caregiver.entity.PartnerOrganization;

public interface PartnerOrganizationRepository extends JpaRepository<PartnerOrganization, UUID> {
    Optional<PartnerOrganization> findByTaxCode(String taxCode);

    List<PartnerOrganization> findByStatusOrderByNameAsc(PartnerOrgStatus status);

    List<PartnerOrganization> findByNameContainingIgnoreCase(String query);

    List<PartnerOrganization> findByStatusAndLicenseExpiresAt(PartnerOrgStatus status, java.time.LocalDate date);

    List<PartnerOrganization> findByStatusAndLicenseExpiresAtBefore(PartnerOrgStatus status, java.time.LocalDate date);
}
