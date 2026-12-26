package vn.homecare.dispatch.client;

import java.util.List;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import vn.homecare.dispatch.dto.request.CandidateSearchRequest;
import vn.homecare.dispatch.dto.response.CandidateAssessmentResponse;
import vn.homecare.dispatch.dto.response.CandidateResponse;

@HttpExchange("/internal/v1/caregivers/candidates")
public interface CaregiverCandidateClient {
    @PostExchange("/search")
    List<CandidateResponse> search(@RequestBody CandidateSearchRequest request);

    @PostExchange("/assess")
    List<CandidateAssessmentResponse> assess(@RequestBody CandidateSearchRequest request);
}
