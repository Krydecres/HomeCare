package vn.homecare.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.catalog.entity.ServiceArea;

public interface ServiceAreaRepository extends JpaRepository<ServiceArea, UUID> {
    Optional<ServiceArea> findByWardCode(String wardCode);

    List<ServiceArea> findAllByOrderByProvinceCodeAscNameAsc();
}
