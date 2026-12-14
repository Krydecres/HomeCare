package vn.homecare.report.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import vn.homecare.report.entity.AuditLog;

/** Append-only audit log (DD-0138). Only {@code save} of new rows and reads are used; the DB rejects UPDATE/DELETE. */
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID>, JpaSpecificationExecutor<AuditLog> {

    boolean existsByEventId(UUID eventId);
}
