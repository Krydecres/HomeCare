package vn.homecare.dispatch.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.dispatch.entity.CaregiverSnapshot;

public interface CaregiverSnapshotRepository extends JpaRepository<CaregiverSnapshot, UUID> {
    List<CaregiverSnapshot> findByDispatchRequestId(UUID dispatchRequestId);

    Optional<CaregiverSnapshot> findByDispatchRequestIdAndCaregiverId(UUID dispatchRequestId, UUID caregiverId);

    boolean existsByDispatchRequestIdAndCaregiverId(UUID dispatchRequestId, UUID caregiverId);

    long countByDispatchRequestId(UUID dispatchRequestId);
}
