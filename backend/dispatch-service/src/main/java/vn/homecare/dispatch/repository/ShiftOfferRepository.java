package vn.homecare.dispatch.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.dispatch.entity.OfferStatus;
import vn.homecare.dispatch.entity.ShiftOffer;

public interface ShiftOfferRepository extends JpaRepository<ShiftOffer, UUID> {
    List<ShiftOffer> findByCaregiverIdOrderBySentAtDesc(UUID caregiverId);

    List<ShiftOffer> findByDispatchRequestIdOrderByScoreDesc(UUID dispatchRequestId);

    Optional<ShiftOffer> findByIdAndCaregiverId(UUID id, UUID caregiverId);

    Optional<ShiftOffer> findByDispatchRequestIdAndCaregiverId(UUID dispatchRequestId, UUID caregiverId);

    boolean existsByDispatchRequestIdAndCaregiverIdAndStatus(
            UUID dispatchRequestId, UUID caregiverId, OfferStatus status);

    List<ShiftOffer> findByStatusAndExpiresAtBefore(OfferStatus status, java.time.Instant before);
}
