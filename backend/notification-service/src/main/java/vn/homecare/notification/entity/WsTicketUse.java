package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** A ws-ticket that has been used once (DD-0147, OQ-042); kept until it expires so it can never be replayed. */
@Entity
@Table(name = "ws_ticket_uses")
@Getter
public class WsTicketUse {

    @Id
    @Column(name = "ticket_id", nullable = false, updatable = false)
    private UUID ticketId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected WsTicketUse() {}

    public WsTicketUse(UUID ticketId, Instant expiresAt) {
        this.ticketId = ticketId;
        this.expiresAt = expiresAt;
    }
}
