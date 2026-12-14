package vn.homecare.notification.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.notification.entity.RecipientProfile;
import vn.homecare.notification.event.EventFields;
import vn.homecare.notification.repository.RecipientProfileRepository;
import vn.homecare.notification.service.RecipientDirectoryService;

/**
 * Keeps {@code recipient_profiles} from events (US-13-007): account.registered / account.roles-changed (roles),
 * account.deleted, caregiver.verified (ward + services), caregiver.suspended, care-recipient.created (customer's ward).
 */
@Service
public class RecipientDirectoryServiceImpl implements RecipientDirectoryService {

    private final RecipientProfileRepository repository;
    private final Clock clock;

    public RecipientDirectoryServiceImpl(RecipientProfileRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void apply(EventEnvelope<JsonNode> event) {
        JsonNode p = event.payload();
        Instant now = Instant.now(clock);
        switch (event.eventType()) {
            case "account.registered" -> {
                RecipientProfile profile = profile(EventFields.uuid(p, "accountId"), now);
                if (profile != null) {
                    p.path("roles").forEach(role -> profile.addRole(role.asString(), now));
                }
            }
            case "account.caregiver-registered" -> {
                RecipientProfile profile = profile(EventFields.uuid(p, "accountId"), now);
                if (profile != null) {
                    profile.addRole("CAREGIVER_PENDING", now);
                }
            }
            case "account.roles-changed" -> {
                RecipientProfile profile = profile(EventFields.uuid(p, "accountId"), now);
                String role = EventFields.text(p, "role");
                if (profile != null && role != null) {
                    if (p.path("granted").asBoolean(true)) {
                        profile.addRole(role, now);
                    } else {
                        profile.removeRole(role, now);
                    }
                }
            }
            case "account.deleted" -> {
                RecipientProfile profile = profile(EventFields.uuid(p, "accountId"), now);
                if (profile != null) {
                    profile.deactivate(now);
                }
            }
            case "caregiver.verified" -> {
                RecipientProfile profile = profile(EventFields.caregiverAccount(p), now);
                if (profile != null) {
                    Set<String> services = new LinkedHashSet<>();
                    p.path("careServiceIds").forEach(s -> services.add(s.asString()));
                    profile.addRole("CAREGIVER", now);
                    profile.locate(EventFields.text(p, "wardCode"), services, now);
                }
            }
            case "caregiver.suspended" -> {
                RecipientProfile profile = profile(EventFields.caregiverAccount(p), now);
                if (profile != null) {
                    profile.removeRole("CAREGIVER", now);
                }
            }
            case "care-recipient.created" -> {
                RecipientProfile profile = profile(EventFields.uuid(p, "customerAccountId"), now);
                if (profile != null) {
                    profile.locate(EventFields.text(p, "wardCode"), null, now);
                }
            }
            default -> {
                // not about audiences
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> audience(Collection<String> roles, Collection<String> wards, Collection<UUID> services) {
        Set<String> serviceIds = new LinkedHashSet<>();
        if (services != null) {
            services.forEach(s -> serviceIds.add(s.toString()));
        }
        return repository.findByActiveTrue().stream()
                .filter(p -> p.roleSet().stream().anyMatch(roles::contains))
                .filter(p -> wards == null || wards.isEmpty() || wards.contains(p.getWardCode()))
                .filter(p -> serviceIds.isEmpty() || p.careServiceSet().stream().anyMatch(serviceIds::contains))
                .map(RecipientProfile::getAccountId)
                .toList();
    }

    private RecipientProfile profile(UUID accountId, Instant now) {
        if (accountId == null) {
            return null;
        }
        return repository.findById(accountId).orElseGet(() -> repository.save(new RecipientProfile(accountId, now)));
    }
}
