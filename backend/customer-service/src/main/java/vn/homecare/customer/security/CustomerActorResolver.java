package vn.homecare.customer.security;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Extracts deterministic accountId and roles from the authenticated Keycloak JWT. */
public final class CustomerActorResolver {

    private CustomerActorResolver() {}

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

    public static String displayNameOrFallback(Jwt jwt) {
        if (jwt == null) {
            return "Khách hàng";
        }
        String name = jwt.getClaimAsString("name");
        if (name != null && !name.isBlank()) {
            return name;
        }
        String preferred = jwt.getClaimAsString("preferred_username");
        return preferred != null && !preferred.isBlank() ? preferred : "Khách hàng HomeCare";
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
