package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.CreateCaregiverTestRequest;
import vn.homecare.caregiver.dto.request.SubmitTestAttemptRequest;
import vn.homecare.caregiver.dto.response.CaregiverTestSessionResponse;
import vn.homecare.caregiver.dto.response.CaregiverTestSummaryResponse;
import vn.homecare.caregiver.dto.response.TestAttemptResponse;

public interface CaregiverTestService {
    CaregiverTestSummaryResponse createTest(CreateCaregiverTestRequest request);

    List<CaregiverTestSummaryResponse> listActiveTests();

    CaregiverTestSessionResponse start(UUID accountId, String testCode);

    TestAttemptResponse submit(UUID accountId, UUID sessionId, SubmitTestAttemptRequest request);

    TestAttemptResponse submitForTest(
            UUID accountId, String testCode, UUID sessionId, SubmitTestAttemptRequest request);
}
