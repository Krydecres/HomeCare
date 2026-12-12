package vn.homecare.notification.security;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.security.KeycloakRoleConverter;

/**
 * Who is calling, from the Keycloak access token only (never from X-User-* headers, R-35): claim {@code accountId} set
 * by identity-service, realm roles.
 */
public final class CurrentAccount {

    private CurrentAccount() {}

    public static UUID id(Jwt jwt) {
        String value = jwt.getClaimAsString("accountId");
        try {
            if (value != null) {
                return UUID.fromString(value);
            }
        } catch (IllegalArgumentException ignored) {
            // fall through
        }
        throw new BusinessException(
                HttpStatus.FORBIDDEN, "ACCOUNT_NOT_LINKED", "Tài khoản chưa được liên kết, vui lòng đăng nhập lại.");
    }

    public static List<String> roles(Jwt jwt) {
        return KeycloakRoleConverter.extractRoles(jwt.getClaims()).stream().toList();
    }
}
