package vn.homecare.dispatch.client;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.dispatch.dto.request.CandidateSearchRequest;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.CandidateAssessmentResponse;

@Component
@Profile("stub")
public class CaregiverCandidateClientStub implements CaregiverCandidateClient {
    @Override
    public List<CandidateResponse> search(CandidateSearchRequest request) {
        return List.of();
    }

    @Override
    public List<CandidateAssessmentResponse> assess(CandidateSearchRequest request) {
        return List.of();
    }
}
