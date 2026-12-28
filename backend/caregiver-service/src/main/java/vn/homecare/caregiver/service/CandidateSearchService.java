package vn.homecare.caregiver.service;

import java.util.List;
import vn.homecare.caregiver.dto.request.CandidateSearchRequest;
import vn.homecare.caregiver.dto.response.CandidateAssessmentResponse;
import vn.homecare.caregiver.dto.response.CandidateResponse;

public interface CandidateSearchService {
    List<CandidateResponse> search(CandidateSearchRequest request);

    List<CandidateAssessmentResponse> assess(CandidateSearchRequest request);
}
