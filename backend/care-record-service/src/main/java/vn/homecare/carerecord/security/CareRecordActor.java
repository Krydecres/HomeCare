package vn.homecare.carerecord.security;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.security.KeycloakRoleConverter;

/** Extracts authenticated HomeCare accountId and roles from a Keycloak JWT (R-35, BookingActor style). */
public final class CareRecordActor {

    private CareRecordActor() {}

    public static UUID accountId(Jwt jwt) {
        if (jwt == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Yêu cầu đăng nhập.");
        }
        String raw = jwt.getClaimAsString("accountId");
        if (raw == null || raw.isBlank()) {
            raw = jwt.getSubject();
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_LINKED", "Tài khoản chưa liên kết mã người dùng.");
        }
    }

    public static boolean hasRole(Jwt jwt, String role) {
        if (jwt == null) {
            return false;
        }
        return KeycloakRoleConverter.extractRoles(jwt.getClaims()).contains(role);
    }
}
