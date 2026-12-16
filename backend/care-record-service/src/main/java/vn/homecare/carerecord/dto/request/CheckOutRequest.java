package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** API-SV10-013: Check-out + báo cáo cuối ca. */
public record CheckOutRequest(@NotNull UUID visitId, Double lat, Double lng, Instant deviceTime, String summary) {}
