package vn.homecare.catalog.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Demand waitlist registration confirmation for COMING_SOON areas (US-04-004). */
public record AreaInterestResponse(UUID id, String wardCode, String careServiceCode, Instant createdAt) {}
