package vn.homecare.caregiver.dto.response;

import java.util.List;

/** Dispatcher-only assessment; exclusion reasons are never returned to customers. */
public record CandidateAssessmentResponse(CandidateResponse candidate, List<String> exclusionReasons) {}
