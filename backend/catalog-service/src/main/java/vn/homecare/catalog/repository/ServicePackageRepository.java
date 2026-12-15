package vn.homecare.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.catalog.entity.ServicePackage;

public interface ServicePackageRepository extends JpaRepository<ServicePackage, UUID> {
    Optional<ServicePackage> findByCode(String code);

    List<ServicePackage> findByVisibleTrueOrderByDiscountBpsDesc();

    List<ServicePackage> findByCareServiceIdAndVisibleTrue(UUID careServiceId);

    List<ServicePackage> findAllByOrderByNameAsc();
}
