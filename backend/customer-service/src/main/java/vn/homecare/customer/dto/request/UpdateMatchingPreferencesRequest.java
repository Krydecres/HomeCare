package vn.homecare.customer.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * Caregiver matching preferences for a care recipient (API-SV05-015, US-02-010). Discriminatory criteria
 * (ethnicity, religion, regional origin) are prohibited by business rule.
 */
public record UpdateMatchingPreferencesRequest(
        @Pattern(regexp = "MALE|FEMALE|ANY") String caregiverGender,
        @Pattern(regexp = "REQUIRED|PREFERRED") String genderPriority,
        @Size(max = 50) String preferredLanguage,
        @Pattern(regexp = "REQUIRED|PREFERRED") String languagePriority,
        Boolean nonSmoking,
        @Pattern(regexp = "REQUIRED|PREFERRED") String nonSmokingPriority,
        @Valid List<String> conditionExperiences,
        @Pattern(regexp = "REQUIRED|PREFERRED") String experiencePriority,
        Map<String, Object> extraCriteria) {}
