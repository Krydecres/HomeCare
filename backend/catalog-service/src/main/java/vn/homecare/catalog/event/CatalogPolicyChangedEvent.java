package vn.homecare.catalog.event;

import java.time.Instant;

/** Payload for routing key {@code catalog.policy-changed} (NM-0073, US-04-006, US-13-006, US-13-008). */
public record CatalogPolicyChangedEvent(
        int policyVersion, String changeType, String wardCode, boolean emergencySuspension, Instant effectiveFrom) {}
