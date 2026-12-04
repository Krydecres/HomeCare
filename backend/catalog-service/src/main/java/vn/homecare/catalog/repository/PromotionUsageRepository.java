package vn.homecare.catalog.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.catalog.entity.PromotionUsage;

public interface PromotionUsageRepository extends JpaRepository<PromotionUsage, UUID> {
    boolean existsByPromotionIdAndAccountId(UUID promotionId, UUID accountId);
}
