package vn.homecare.catalog.security;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Extracts deterministic UUID accountId from JWT ({@code accountId} claim or UUID/nameUUID of {@code sub}). */
public final class CatalogActorResolver {

    private CatalogActorResolver() {}

    public static UUID accountId(Jwt jwt) {
        if (jwt == null) {
            return UUID.nameUUIDFromBytes("anonymous".getBytes(StandardCharsets.UTF_8));
        }
        String claim = jwt.getClaimAsString("accountId");
        String raw = claim != null && !claim.isBlank() ? claim : jwt.getSubject();
        try {
            return UUID.fromString(raw);
        } catch (RuntimeException ex) {
            return UUID.nameUUIDFromBytes(String.valueOf(raw).getBytes(StandardCharsets.UTF_8));
        }
    }

    public static String actorLabel(Jwt jwt) {
        if (jwt == null) {
            return "system";
        }
        String claim = jwt.getClaimAsString("accountId");
        return claim != null && !claim.isBlank() ? claim : jwt.getSubject();
    }
}
