package vn.homecare.gateway.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import vn.homecare.common.exception.GlobalExceptionHandler;

/**
 * The session has no usable Keycloak token any more (refresh rejected, SSO session ended, gateway restarted): end the
 * session and answer 401 {@code SESSION_EXPIRED} so the web asks to log in again, instead of 500 on every call.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SessionTokenExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(SessionTokenExceptionHandler.class);

    @ExceptionHandler(ClientAuthorizationException.class)
    public ProblemDetail handleLostToken(ClientAuthorizationException ex, HttpServletRequest request) {
        log.info("Session ended, no usable token: {}", ex.getError().getErrorCode());
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hạn");
        problem.setProperty(GlobalExceptionHandler.ERROR_CODE, "SESSION_EXPIRED");
        return problem;
    }
}
