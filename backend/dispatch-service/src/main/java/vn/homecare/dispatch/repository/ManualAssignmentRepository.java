package vn.homecare.dispatch.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.dispatch.entity.ManualAssignment;

public interface ManualAssignmentRepository extends JpaRepository<ManualAssignment, UUID> {
    List<ManualAssignment> findByDispatchRequestId(UUID dispatchRequestId);
}
