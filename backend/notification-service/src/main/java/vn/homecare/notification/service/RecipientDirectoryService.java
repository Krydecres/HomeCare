package vn.homecare.notification.service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import vn.homecare.common.event.EventEnvelope;

/** Audience read model (roles, ward, services per account) built from events (US-13-007, R-07). */
public interface RecipientDirectoryService {

    void apply(EventEnvelope<JsonNode> event);

    /** Active accounts having one of {@code roles}, in one of {@code wards} / offering one of {@code services}. */
    List<UUID> audience(Collection<String> roles, Collection<String> wards, Collection<UUID> services);
}
