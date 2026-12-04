package vn.homecare.catalog.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for routing key {@code catalog.price-changed} (NM-0072, US-04-003). */
public record CatalogPriceChangedEvent(UUID careServiceId, String changeType, Instant changedAt) {}
