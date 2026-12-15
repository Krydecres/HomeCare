package vn.homecare.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.catalog.entity.Surcharge;
import vn.homecare.catalog.entity.SurchargeType;

public interface SurchargeRepository extends JpaRepository<Surcharge, UUID> {
    Optional<Surcharge> findBySurchargeType(SurchargeType surchargeType);

    List<Surcharge> findByActiveTrueOrderBySurchargeTypeAsc();

    List<Surcharge> findAllByOrderBySurchargeTypeAsc();
}
