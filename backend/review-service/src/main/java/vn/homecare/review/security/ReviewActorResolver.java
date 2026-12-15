package vn.homecare.review.security;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Extracts deterministic accountId, anonymized reviewer display name, and roles from JWT. */
public final class ReviewActorResolver {

    private ReviewActorResolver() {}

    public static UUID accountId(Jwt jwt) {
        if (jwt == null) {
            throw new IllegalStateException("Missing JWT principal");
        }
        String claim = jwt.getClaimAsString("accountId");
        String raw = claim != null && !claim.isBlank() ? claim : jwt.getSubject();
        try {
            return UUID.fromString(raw);
        } catch (RuntimeException ex) {
            return UUID.nameUUIDFromBytes(String.valueOf(raw).getBytes(StandardCharsets.UTF_8));
        }
    }

    /** Anonymizes customer name for public reviews per US-12-001 (e.g. "Phạm Minh Tuấn" → "Phạm M. ***"). */
    public static String anonymizeDisplayName(Jwt jwt) {
        String name = jwt != null ? jwt.getClaimAsString("name") : null;
        if (name == null || name.isBlank()) {
            return "Khách hàng ẩn danh";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].charAt(0) + "***";
        }
        return parts[0] + " " + parts[1].charAt(0) + ". ***";
    }

    public static Set<String> currentRoles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return Set.of();
        }
        Collection<? extends GrantedAuthority> authorities = auth.getAuthorities();
        if (authorities == null) {
            return Set.of();
        }
        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .collect(Collectors.toSet());
    }
}
