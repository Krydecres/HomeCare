package vn.homecare.payment.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.payment.entity.TaxWithholding;

public interface TaxWithholdingRepository extends JpaRepository<TaxWithholding, UUID> {

    Optional<TaxWithholding> findByCaregiverIdAndPeriod(UUID caregiverId, String period);

    List<TaxWithholding> findByCaregiverIdOrderByPeriodDesc(UUID caregiverId);

    @Query("SELECT COALESCE(SUM(t.withheldVnd), 0) FROM TaxWithholding t WHERE t.period = :period")
    long sumWithheldForPeriod(@Param("period") String period);
}
