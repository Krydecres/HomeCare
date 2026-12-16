package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.caregiver.dto.request.CreateCaregiverTestRequest;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.CaregiverTestRepository;
import vn.homecare.caregiver.repository.CaregiverTestSessionRepository;
import vn.homecare.caregiver.repository.TestAttemptRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.common.exception.BusinessException;

class CaregiverTestServiceImplTest {
    private final CaregiverTestRepository tests = mock(CaregiverTestRepository.class);
    private final CaregiverTestServiceImpl service = new CaregiverTestServiceImpl(
            mock(CaregiverRepository.class),
            tests,
            mock(CaregiverTestSessionRepository.class),
            mock(TestAttemptRepository.class),
            mock(CaregiverSkillRepository.class),
            mock(VerificationCheckRepository.class),
            JsonMapper.builder().build());

    @Test
    void rejectsQuestionWhoseCorrectAnswerIsNotOneOfItsOptions() {
        var question = new CreateCaregiverTestRequest.Question(
                "q1",
                "SAFETY",
                "Prompt?",
                List.of(
                        new CreateCaregiverTestRequest.Option("a", "A"),
                        new CreateCaregiverTestRequest.Option("b", "B")),
                "missing",
                "SAFE_TRANSFER");

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.createTest(new CreateCaregiverTestRequest("SAFE-01", List.of(question), 80, 30)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals("TEST_BANK_INVALID", error.getErrorCode());
        verifyNoInteractions(tests);
    }
}
