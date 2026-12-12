package vn.homecare.notification.repository;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.notification.entity.WsTicketUse;

public interface WsTicketUseRepository extends JpaRepository<WsTicketUse, UUID> {

    /** Atomic "use once": 1 if the ticket was not used before, 0 if it was (replay). */
    @Modifying
    @Query(
            value = "INSERT INTO {h-schema}ws_ticket_uses (ticket_id, expires_at) "
                    + "VALUES (CAST(:id AS uuid), CAST(:expiresAt AS timestamptz)) ON CONFLICT (ticket_id) DO NOTHING",
            nativeQuery = true)
    int markUsed(@Param("id") UUID id, @Param("expiresAt") Instant expiresAt);

    @Modifying
    @Query("DELETE FROM WsTicketUse t WHERE t.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
