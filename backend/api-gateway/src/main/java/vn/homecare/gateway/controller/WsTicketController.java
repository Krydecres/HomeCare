package vn.homecare.gateway.controller;

import io.swagger.v3.oas.annotations.Operation;
import java.time.Duration;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.common.security.KeycloakRoleConverter;
import vn.homecare.common.security.WsTicketCodec;
import vn.homecare.gateway.dto.response.WsTicketResponse;

/**
 * API-SV01-004 (OQ-042 option a, R-08): one-time ticket (60 s) for the WebSocket {@code /ws} of notification-service.
 * The browser keeps no token; nginx forwards {@code /ws} to notification-service, which checks this ticket in STOMP
 * CONNECT. Security core (R-35) – owner TV1.
 */
@RestController
@RequestMapping("/api/v1/me")
public class WsTicketController {

    static final Duration TTL = Duration.ofSeconds(60);

    private final WsTicketCodec codec;

    public WsTicketController(WsTicketCodec codec) {
        this.codec = codec;
    }

    @Operation(summary = "Vé dùng 1 lần để mở WebSocket /ws", operationId = "getWsTicket")
    @GetMapping("/ws-ticket")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getWsTicket(@AuthenticationPrincipal OidcUser user) {
        String accountId = user.getClaimAsString("accountId");
        if (accountId == null) {
            return problem(
                    HttpStatus.FORBIDDEN, "ACCOUNT_NOT_LINKED", "Tài khoản chưa được liên kết, hãy đăng nhập lại.");
        }
        if (!codec.isConfigured()) {
            return problem(HttpStatus.SERVICE_UNAVAILABLE, "REALTIME_UNAVAILABLE", "Kênh realtime chưa được cấu hình.");
        }
        List<String> roles = KeycloakRoleConverter.extractRoles(user.getClaims());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new WsTicketResponse(codec.issue(accountId, roles, TTL), TTL.toSeconds()));
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("errorCode", code);
        return ResponseEntity.status(status).body(problem);
    }
}
