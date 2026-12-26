package vn.homecare.payment.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.payment.entity.EarningLine;

public interface EarningLineRepository extends JpaRepository<EarningLine, UUID> {

    Optional<EarningLine> findByShiftIdAndWalletId(UUID shiftId, UUID walletId);

    List<EarningLine> findByShiftId(UUID shiftId);

    List<EarningLine> findByBookingId(UUID bookingId);

    List<EarningLine> findByCaregiverIdAndStatus(UUID caregiverId, vn.homecare.payment.entity.EarningStatus status);

    @Query("""
            SELECT e FROM EarningLine e
            WHERE e.walletId = :walletId
              AND e.completedAt >= :from
              AND e.completedAt <= :to
            """)
    Page<EarningLine> searchByWallet(
            @Param("walletId") UUID walletId, @Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query("""
            SELECT e FROM EarningLine e
            WHERE e.status = vn.homecare.payment.entity.EarningStatus.PENDING
              AND e.availableAt <= :now
            """)
    List<EarningLine> findReleasableEarnings(@Param("now") Instant now);

    @Query("""
            SELECT e FROM EarningLine e
            WHERE e.partnerOrgId = :partnerOrgId
              AND e.completedAt >= :from
              AND e.completedAt < :to
            ORDER BY e.completedAt ASC
            """)
    Page<EarningLine> findPartnerLinesForPeriod(
            @Param("partnerOrgId") UUID partnerOrgId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);

    List<EarningLine> findByPartnerOrgIdAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
            UUID partnerOrgId, Instant from, Instant to);
}
