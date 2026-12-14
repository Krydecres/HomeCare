package vn.homecare.payment.security;

import java.util.Collection;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.common.exception.BusinessException;

/** Extracts HomeCare actor identity, partnerOrgId and step-up verification claims from JWT (R-35). */
public final class PaymentActor {

    private PaymentActor() {}

    public static UUID accountId(Jwt jwt) {
        if (jwt == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Thiếu token xác thực.");
        }
        String raw = jwt.getClaimAsString("accountId");
        if (raw == null || raw.isBlank()) {
            raw = jwt.getSubject();
        }
        try {
            return UUID.fromString(raw);
        } catch (RuntimeException ex) {
            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED, "INVALID_ACCOUNT_CLAIM", "Token không chứa accountId hợp lệ.");
        }
    }

    public static UUID partnerOrgId(Jwt jwt) {
        if (jwt == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Thiếu token xác thực.");
        }
        String raw = jwt.getClaimAsString("partnerOrgId");
        if (raw == null || raw.isBlank()) {
            raw = jwt.getClaimAsString("partner_org_id");
        }
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "PARTNER_ORG_REQUIRED", "Tài khoản chưa liên kết bệnh viện đối tác.");
        }
        try {
            return UUID.fromString(raw);
        } catch (RuntimeException ex) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "INVALID_PARTNER_CLAIM", "partnerOrgId trong token không hợp lệ.");
        }
    }

    public static String fullName(Jwt jwt) {
        if (jwt == null) {
            return null;
        }
        String name = jwt.getClaimAsString("name");
        if (name == null || name.isBlank()) {
            name = jwt.getClaimAsString("fullName");
        }
        return name;
    }

    public static boolean hasStepUpVerification(Jwt jwt) {
        if (jwt == null) {
            return false;
        }
        Boolean otpClaim = jwt.getClaimAsBoolean("otpVerified");
        if (Boolean.TRUE.equals(otpClaim)) {
            return true;
        }
        Object amr = jwt.getClaim("amr");
        if (amr instanceof Collection<?> list
                && list.stream().anyMatch(v -> "otp".equalsIgnoreCase(String.valueOf(v)))) {
            return true;
        }
        String acr = jwt.getClaimAsString("acr");
        return "aal2".equalsIgnoreCase(acr) || "step-up".equalsIgnoreCase(acr);
    }

    public static boolean hasRole(Jwt jwt, String role) {
        if (jwt == null) {
            return false;
        }
        Object directRoles = jwt.getClaim("roles");
        if (directRoles instanceof Collection<?> list
                && list.stream().anyMatch(r -> role.equalsIgnoreCase(String.valueOf(r)))) {
            return true;
        }
        Object realmAccess = jwt.getClaim("realm_access");
        if (realmAccess instanceof java.util.Map<?, ?> map
                && map.get("roles") instanceof Collection<?> realmRoles
                && realmRoles.stream().anyMatch(r -> role.equalsIgnoreCase(String.valueOf(r)))) {
            return true;
        }
        return false;
    }
}
