package vn.homecare.review.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Caregiver reputation score and component breakdown (US-12-003). */
public record ReputationScoreResponse(
        UUID caregiverId,
        BigDecimal score,
        Map<String, Object> components,
        List<Map<String, Object>> history,
        boolean belowThresholdWarning,
        Instant updatedAt) {}
