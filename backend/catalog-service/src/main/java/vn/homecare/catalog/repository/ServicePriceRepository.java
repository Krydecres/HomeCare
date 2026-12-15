package vn.homecare.catalog.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.catalog.entity.ServicePrice;

public interface ServicePriceRepository extends JpaRepository<ServicePrice, UUID> {
    List<ServicePrice> findByCareServiceIdOrderByPriceUnitAscEffectiveFromDesc(UUID careServiceId);

    void deleteByCareServiceId(UUID careServiceId);
}
