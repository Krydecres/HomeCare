package vn.homecare.common.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import tools.jackson.databind.json.JsonMapper;

/**
 * Short-lived ticket that lets the browser open the WebSocket {@code /ws} without ever holding an access token (OQ-042
 * option a, R-08). The api-gateway issues it for the logged-in session (GET /api/v1/me/ws-ticket, 60 s); nginx forwards
 * {@code /ws} straight to notification-service, which checks the ticket in STOMP CONNECT and accepts each one only once.
 *
 * <p>Format: {@code base64url(json claims) "." base64url(HMAC-SHA256(claims))}, key from env {@code WS_TICKET_SECRET}
 * (base64, ≥ 32 bytes) shared by api-gateway and notification-service only. Security core (R-35) – owner TV1.
 */
public class WsTicketCodec {

    /** Claims of a ticket: the account, its realm roles, expiry and a unique id for one-time use. */
    public record WsTicketClaims(String accountId, List<String> roles, Instant expiresAt, UUID ticketId) {}

    private static final String ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();

    private final SecretKeySpec key;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public WsTicketCodec(String base64Secret, JsonMapper jsonMapper, Clock clock) {
        if (base64Secret == null || base64Secret.isBlank()) {
            this.key = null;
        } else {
            byte[] secret = Base64.getDecoder().decode(base64Secret.trim());
            if (secret.length < 32) {
                throw new IllegalStateException("WS_TICKET_SECRET must be at least 32 bytes");
            }
            this.key = new SecretKeySpec(secret, ALGORITHM);
        }
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    public boolean isConfigured() {
        return key != null;
    }

    public String issue(String accountId, List<String> roles, Duration ttl) {
        WsTicketClaims claims = new WsTicketClaims(
                accountId, List.copyOf(roles), Instant.now(clock).plus(ttl), UUID.randomUUID());
        String body = B64.encodeToString(jsonMapper.writeValueAsBytes(claims));
        return body + "." + B64.encodeToString(sign(body));
    }

    /**
     * Checks signature and expiry. Throws {@link IllegalArgumentException} when invalid; one-time use is the caller's job
     * (it must remember {@link WsTicketClaims#ticketId()} until expiry).
     */
    public WsTicketClaims verify(String ticket) {
        if (ticket == null || ticket.length() > 2048) {
            throw new IllegalArgumentException("ticket missing");
        }
        int dot = ticket.indexOf('.');
        if (dot <= 0) {
            throw new IllegalArgumentException("ticket malformed");
        }
        String body = ticket.substring(0, dot);
        byte[] signature;
        try {
            signature = B64D.decode(ticket.substring(dot + 1));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("ticket malformed", e);
        }
        if (!MessageDigest.isEqual(sign(body), signature)) {
            throw new IllegalArgumentException("ticket signature invalid");
        }
        WsTicketClaims claims;
        try {
            claims = jsonMapper.readValue(new String(B64D.decode(body), StandardCharsets.UTF_8), WsTicketClaims.class);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("ticket malformed", e);
        }
        if (claims.accountId() == null || claims.ticketId() == null || claims.expiresAt() == null) {
            throw new IllegalArgumentException("ticket incomplete");
        }
        if (!claims.expiresAt().isAfter(Instant.now(clock))) {
            throw new IllegalArgumentException("ticket expired");
        }
        return claims;
    }

    private byte[] sign(String body) {
        if (key == null) {
            throw new IllegalStateException("homecare.security.ws-ticket-secret (WS_TICKET_SECRET) is not set");
        }
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal(body.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot sign ws ticket", e);
        }
    }
}
