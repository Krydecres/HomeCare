package vn.homecare.customer.dto.response;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Matching criteria response with candidate pool reduction warning (API-SV05-015, US-02-010). */
public record MatchingPreferencesResponse(
        UUID careRecipientId,
        Map<String, Object> preferences,
        int requiredCriteriaCount,
        boolean mayReduceCandidatesWarning,
        List<String> warningMessages) {}
