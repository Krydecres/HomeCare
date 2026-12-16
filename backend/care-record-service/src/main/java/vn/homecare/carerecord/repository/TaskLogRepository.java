package vn.homecare.carerecord.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.TaskLog;

public interface TaskLogRepository extends JpaRepository<TaskLog, UUID> {

    List<TaskLog> findByVisitId(UUID visitId);

    Optional<TaskLog> findByVisitIdAndCareTaskId(UUID visitId, UUID careTaskId);
}
