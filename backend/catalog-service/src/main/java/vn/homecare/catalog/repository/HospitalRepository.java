package vn.homecare.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.catalog.entity.Hospital;

public interface HospitalRepository extends JpaRepository<Hospital, UUID> {
    Optional<Hospital> findByCode(String code);

    List<Hospital> findByVisibleTrueOrderByNameAsc();

    List<Hospital> findByWardCodeAndVisibleTrueOrderByNameAsc(String wardCode);

    List<Hospital> findAllByOrderByNameAsc();
}
