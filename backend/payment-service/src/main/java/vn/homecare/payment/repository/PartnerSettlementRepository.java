package vn.homecare.payment.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.payment.entity.PartnerSettlement;

public interface PartnerSettlementRepository extends JpaRepository<PartnerSettlement, UUID> {

    Page<PartnerSettlement> findByPartnerOrgIdOrderByPeriodDesc(UUID partnerOrgId, Pageable pageable);

    Optional<PartnerSettlement> findByPartnerOrgIdAndPeriod(UUID partnerOrgId, String period);
}
