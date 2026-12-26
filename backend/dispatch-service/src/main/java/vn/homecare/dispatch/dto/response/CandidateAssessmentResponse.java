package vn.homecare.dispatch.dto.response;

import java.util.List;

public record CandidateAssessmentResponse(CandidateResponse candidate, List<String> exclusionReasons) {}
