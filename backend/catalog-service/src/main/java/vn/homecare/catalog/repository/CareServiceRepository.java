package vn.homecare.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.catalog.entity.CareService;
import vn.homecare.catalog.entity.ServiceCategory;

public interface CareServiceRepository extends JpaRepository<CareService, UUID> {
    Optional<CareService> findByCode(String code);

    boolean existsByCode(String code);

    List<CareService> findByVisibleTrueOrderByNameAsc();

    List<CareService> findByCategoryAndVisibleTrueOrderByNameAsc(ServiceCategory category);

    List<CareService> findAllByOrderByCategoryAscNameAsc();
}
