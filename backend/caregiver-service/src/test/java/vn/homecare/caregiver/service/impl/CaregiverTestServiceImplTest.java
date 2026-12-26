package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.caregiver.dto.request.CreateCaregiverTestRequest;
import vn.homecare.caregiver.dto.request.SubmitTestAttemptRequest;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverTest;
import vn.homecare.caregiver.entity.CaregiverTestSession;
import vn.homecare.caregiver.entity.SkillSource;
import vn.homecare.caregiver.entity.TestAttempt;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.CaregiverTestRepository;
import vn.homecare.caregiver.repository.CaregiverTestSessionRepository;
import vn.homecare.caregiver.repository.TestAttemptRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.common.exception.BusinessException;

class CaregiverTestServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final CaregiverTestRepository tests = mock(CaregiverTestRepository.class);
    private final CaregiverTestSessionRepository sessions = mock(CaregiverTestSessionRepository.class);
    private final TestAttemptRepository attempts = mock(TestAttemptRepository.class);
    private final CaregiverSkillRepository skills = mock(CaregiverSkillRepository.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final CaregiverTestServiceImpl service = new CaregiverTestServiceImpl(
            caregivers, tests, sessions, attempts, skills, mock(VerificationCheckRepository.class), json);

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

    @Test
    void rejectsBankWithTooFewQuestionsOrMixedSkills() {
        var question = new CreateCaregiverTestRequest.Question(
                "q1",
                "FIRST_AID",
                "Prompt?",
                List.of(
                        new CreateCaregiverTestRequest.Option("a", "A"),
                        new CreateCaregiverTestRequest.Option("b", "B")),
                "a",
                "TEST_FIRST_AID");
        var tooSmall = assertThrows(
                BusinessException.class,
                () -> service.createTest(new CreateCaregiverTestRequest("FIRST_AID", List.of(question), 80, 20)));
        assertEquals("TEST_BANK_INVALID", tooSmall.getErrorCode());
        var mixed = IntStream.range(0, 6)
                .mapToObj(i -> new CreateCaregiverTestRequest.Question(
                        "q" + i,
                        "FIRST_AID",
                        "Prompt?",
                        question.options(),
                        "a",
                        i == 5 ? "OTHER_SKILL" : "TEST_FIRST_AID"))
                .toList();
        var mixedError = assertThrows(
                BusinessException.class,
                () -> service.createTest(new CreateCaregiverTestRequest("FIRST_AID", mixed, 80, 20)));
        assertEquals("TEST_BANK_INVALID", mixedError.getErrorCode());
    }

    @Test
    void failedAttemptCannotRestartBeforeSevenDays() throws Exception {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = caregiver(accountId);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(tests.findFirstByTestCodeAndActiveTrueOrderByTestVersionDesc("FIRST_AID"))
                .thenReturn(Optional.of(test("FIRST_AID")));
        TestAttempt failed = new TestAttempt();
        failed.setPassed(false);
        failed.setTakenAt(Instant.now().minusSeconds(6 * 24 * 3600));
        when(attempts.findByCaregiverIdAndTestCodeOrderByTakenAtDesc(caregiver.getId(), "FIRST_AID"))
                .thenReturn(List.of(failed));

        BusinessException error = assertThrows(BusinessException.class, () -> service.start(accountId, "FIRST_AID"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, error.getStatus());
        assertEquals("TEST_RETRY_COOLDOWN", error.getErrorCode());
    }

    @Test
    void fourthAttemptIsBlocked() throws Exception {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = caregiver(accountId);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(tests.findFirstByTestCodeAndActiveTrueOrderByTestVersionDesc("FIRST_AID"))
                .thenReturn(Optional.of(test("FIRST_AID")));
        when(attempts.findByCaregiverIdAndTestCodeOrderByTakenAtDesc(caregiver.getId(), "FIRST_AID"))
                .thenReturn(
                        IntStream.range(0, 3).mapToObj(i -> new TestAttempt()).toList());

        BusinessException error = assertThrows(BusinessException.class, () -> service.start(accountId, "FIRST_AID"));
        assertEquals("TEST_ATTEMPT_LIMIT_REACHED", error.getErrorCode());
    }

    @Test
    void seededStyleBankStartsWithFiveQuestionsAndExpires() throws Exception {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = caregiver(accountId);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(tests.findFirstByTestCodeAndActiveTrueOrderByTestVersionDesc("FIRST_AID"))
                .thenReturn(Optional.of(test("FIRST_AID")));
        when(attempts.findByCaregiverIdAndTestCodeOrderByTakenAtDesc(caregiver.getId(), "FIRST_AID"))
                .thenReturn(List.of());
        when(sessions.save(any(CaregiverTestSession.class))).thenAnswer(invocation -> {
            CaregiverTestSession session = invocation.getArgument(0);
            session.setId(UUID.randomUUID());
            return session;
        });

        var result = service.start(accountId, "FIRST_AID");
        assertEquals(5, result.questions().size());
        assertTrue(result.expiresAt().isAfter(Instant.now().plusSeconds(19 * 60)));
        assertTrue(result.questions().stream().allMatch(q -> q.options().size() == 2));
    }

    @Test
    void eightyPercentAwardsOnlyTheTestedSkill() throws Exception {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = caregiver(accountId);
        CaregiverTestSession session = new CaregiverTestSession();
        session.setId(UUID.randomUUID());
        session.setCaregiverId(caregiver.getId());
        session.setTestCode("FIRST_AID");
        session.setTestVersion(1);
        session.setQuestionIds(new String[] {"q0", "q1", "q2", "q3", "q4"});
        session.setExpiresAt(Instant.now().plusSeconds(1200));
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(sessions.findByIdAndCaregiverId(session.getId(), caregiver.getId()))
                .thenReturn(Optional.of(session));
        when(tests.findByTestCodeAndTestVersion("FIRST_AID", 1)).thenReturn(Optional.of(test("FIRST_AID")));
        when(attempts.save(any(TestAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(skills.findByCaregiverIdAndSkillCode(caregiver.getId(), "TEST_FIRST_AID"))
                .thenReturn(Optional.empty());

        var result = service.submit(
                accountId,
                session.getId(),
                new SubmitTestAttemptRequest(Map.of("q0", "a", "q1", "a", "q2", "a", "q3", "a", "q4", "b")));
        assertTrue(result.passed());
        assertEquals(80.0, result.score());
        assertEquals(List.of("TEST_FIRST_AID"), result.badges());
        org.mockito.Mockito.verify(skills)
                .save(org.mockito.ArgumentMatchers.argThat(skill ->
                        skill.getSource() == SkillSource.TESTED && "TEST_FIRST_AID".equals(skill.getSkillCode())));
    }

    private static Caregiver caregiver(UUID accountId) {
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        return caregiver;
    }

    private CaregiverTest test(String code) throws Exception {
        CaregiverTest test = new CaregiverTest();
        test.setTestCode(code);
        test.setTestVersion(1);
        test.setTimeLimitMinutes(20);
        test.setPassingScore(80);
        var questions = IntStream.range(0, 6)
                .mapToObj(i -> Map.of(
                        "id",
                        "q" + i,
                        "topicCode",
                        "FIRST_AID",
                        "prompt",
                        "Prompt " + i,
                        "options",
                        List.of(Map.of("id", "a", "label", "A"), Map.of("id", "b", "label", "B")),
                        "correctOptionId",
                        "a",
                        "skillCode",
                        "TEST_FIRST_AID"))
                .toList();
        test.setQuestionsJson(json.writeValueAsString(questions));
        return test;
    }
}
