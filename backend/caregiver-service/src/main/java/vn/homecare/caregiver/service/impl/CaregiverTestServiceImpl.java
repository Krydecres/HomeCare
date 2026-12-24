package vn.homecare.caregiver.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.caregiver.dto.request.CreateCaregiverTestRequest;
import vn.homecare.caregiver.dto.request.SubmitTestAttemptRequest;
import vn.homecare.caregiver.dto.response.CaregiverTestQuestionResponse;
import vn.homecare.caregiver.dto.response.CaregiverTestSessionResponse;
import vn.homecare.caregiver.dto.response.CaregiverTestSummaryResponse;
import vn.homecare.caregiver.dto.response.TestAttemptResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverSkill;
import vn.homecare.caregiver.entity.CaregiverTest;
import vn.homecare.caregiver.entity.CaregiverTestSession;
import vn.homecare.caregiver.entity.CheckType;
import vn.homecare.caregiver.entity.SkillSource;
import vn.homecare.caregiver.entity.TestAttempt;
import vn.homecare.caregiver.entity.VerificationCheck;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.CaregiverTestRepository;
import vn.homecare.caregiver.repository.CaregiverTestSessionRepository;
import vn.homecare.caregiver.repository.TestAttemptRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.service.CaregiverTestService;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;

@Service
public class CaregiverTestServiceImpl implements CaregiverTestService {
    private static final int QUESTION_COUNT = 5;
    private static final int MIN_BANK_SIZE = 6;
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration RETRY_DELAY = Duration.ofDays(7);
    private final CaregiverRepository caregiverRepository;
    private final CaregiverTestRepository testRepository;
    private final CaregiverTestSessionRepository sessionRepository;
    private final TestAttemptRepository attemptRepository;
    private final CaregiverSkillRepository skillRepository;
    private final VerificationCheckRepository checkRepository;
    private final JsonMapper objectMapper;

    public CaregiverTestServiceImpl(
            CaregiverRepository caregiverRepository,
            CaregiverTestRepository testRepository,
            CaregiverTestSessionRepository sessionRepository,
            TestAttemptRepository attemptRepository,
            CaregiverSkillRepository skillRepository,
            VerificationCheckRepository checkRepository,
            JsonMapper objectMapper) {
        this.caregiverRepository = caregiverRepository;
        this.testRepository = testRepository;
        this.sessionRepository = sessionRepository;
        this.attemptRepository = attemptRepository;
        this.skillRepository = skillRepository;
        this.checkRepository = checkRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public CaregiverTestSummaryResponse createTest(CreateCaregiverTestRequest request) {
        validateQuestionBank(request.questions());
        int version = testRepository
                .findFirstByTestCodeOrderByTestVersionDesc(request.testCode())
                .map(t -> t.getTestVersion() + 1)
                .orElse(1);
        try {
            CaregiverTest test = new CaregiverTest();
            test.setTestCode(request.testCode().strip());
            test.setTestVersion(version);
            test.setQuestionsJson(objectMapper.writeValueAsString(request.questions()));
            test.setPassingScore(request.passingScore());
            test.setTimeLimitMinutes(request.timeLimitMinutes());
            testRepository
                    .findFirstByTestCodeAndActiveTrueOrderByTestVersionDesc(request.testCode())
                    .ifPresent(previous -> previous.setActive(false));
            CaregiverTest saved = testRepository.save(test);
            return summary(saved);
        } catch (JacksonException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "TEST_BANK_INVALID", "Ngân hàng câu hỏi không hợp lệ.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<CaregiverTestSummaryResponse> listActiveTests() {
        return testRepository.findByActiveTrueOrderByTestCodeAscTestVersionDesc().stream()
                .map(this::summary)
                .toList();
    }

    @Override
    @Transactional
    public CaregiverTestSessionResponse start(UUID accountId, String testCode) {
        Caregiver caregiver = requireCaregiver(accountId);
        CaregiverTest test = testRepository
                .findFirstByTestCodeAndActiveTrueOrderByTestVersionDesc(testCode)
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "TEST_NOT_FOUND"));
        List<TestAttempt> attempts =
                attemptRepository.findByCaregiverIdAndTestCodeOrderByTakenAtDesc(caregiver.getId(), testCode);
        if (attempts.size() >= MAX_ATTEMPTS) throw failure(HttpStatus.CONFLICT, "TEST_ATTEMPT_LIMIT_REACHED");
        if (!attempts.isEmpty() && !attempts.get(0).isPassed()) {
            Instant retryAfter = attempts.get(0).getTakenAt().plus(RETRY_DELAY);
            if (Instant.now().isBefore(retryAfter))
                throw new BusinessException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "TEST_RETRY_COOLDOWN",
                        "Chỉ có thể làm lại bài sau " + retryAfter + ".");
        }
        List<JsonNode> bank = readQuestions(test);
        if (bank.size() < MIN_BANK_SIZE) throw failure(HttpStatus.SERVICE_UNAVAILABLE, "TEST_BANK_INCOMPLETE");
        Collections.shuffle(bank);
        List<JsonNode> selected = bank.subList(0, QUESTION_COUNT);
        List<String> ids = selected.stream().map(q -> q.path("id").asText()).toList();
        CaregiverTestSession session = new CaregiverTestSession();
        session.setCaregiverId(caregiver.getId());
        session.setTestCode(test.getTestCode());
        session.setTestVersion(test.getTestVersion());
        session.setQuestionIds(ids.toArray(String[]::new));
        session.setExpiresAt(Instant.now().plusSeconds(test.getTimeLimitMinutes() * 60L));
        session = sessionRepository.save(session);
        return new CaregiverTestSessionResponse(
                session.getId(),
                testCode,
                session.getExpiresAt(),
                selected.stream().map(this::publicQuestion).toList());
    }

    @Override
    @Transactional
    public TestAttemptResponse submitForTest(
            UUID accountId, String testCode, UUID sessionId, SubmitTestAttemptRequest request) {
        Caregiver caregiver = requireCaregiver(accountId);
        CaregiverTestSession session = sessionRepository
                .findByIdAndCaregiverId(sessionId, caregiver.getId())
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "TEST_SESSION_NOT_FOUND"));
        if (!session.getTestCode().equals(testCode)) throw failure(HttpStatus.NOT_FOUND, "TEST_SESSION_NOT_FOUND");
        return submit(accountId, sessionId, request);
    }

    @Override
    @Transactional
    public TestAttemptResponse submit(UUID accountId, UUID sessionId, SubmitTestAttemptRequest request) {
        Caregiver caregiver = requireCaregiver(accountId);
        CaregiverTestSession session = sessionRepository
                .findByIdAndCaregiverId(sessionId, caregiver.getId())
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "TEST_SESSION_NOT_FOUND"));
        if (session.getSubmittedAt() != null) throw failure(HttpStatus.CONFLICT, "TEST_SESSION_ALREADY_SUBMITTED");
        Instant now = Instant.now();
        if (now.isAfter(session.getExpiresAt())) throw failure(HttpStatus.GONE, "TEST_SESSION_EXPIRED");
        CaregiverTest test = testRepository
                .findByTestCodeAndTestVersion(session.getTestCode(), session.getTestVersion())
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "TEST_NOT_FOUND"));
        Map<String, JsonNode> byId = new java.util.HashMap<>();
        readQuestions(test).forEach(q -> byId.put(q.path("id").asText(), q));
        if (!request.answers().keySet().equals(Set.of(session.getQuestionIds())))
            throw failure(HttpStatus.BAD_REQUEST, "TEST_ANSWERS_INVALID");
        int correct = 0;
        Set<String> earnedSkills = new HashSet<>();
        for (String questionId : session.getQuestionIds()) {
            JsonNode question = byId.get(questionId);
            String answer = request.answers().get(questionId);
            boolean validOption = false;
            for (JsonNode option : question.path("options"))
                if (option.path("id").asText().equals(answer)) validOption = true;
            if (!validOption) throw failure(HttpStatus.BAD_REQUEST, "TEST_ANSWERS_INVALID");
            if (question.path("correctOptionId").asText().equals(answer)) {
                correct++;
                earnedSkills.add(question.path("skillCode").asText());
            }
        }
        double score = (correct * 100.0) / session.getQuestionIds().length;
        boolean passed = score >= test.getPassingScore();
        TestAttempt attempt = new TestAttempt();
        attempt.setCaregiverId(caregiver.getId());
        attempt.setTestCode(test.getTestCode());
        attempt.setScore(score);
        attempt.setPassed(passed);
        attempt.setTakenAt(now);
        attempt = attemptRepository.save(attempt);
        session.setSubmittedAt(now);
        sessionRepository.save(session);
        if (passed)
            for (String skillCode : earnedSkills) {
                CaregiverSkill skill = skillRepository
                        .findByCaregiverIdAndSkillCode(caregiver.getId(), skillCode)
                        .orElseGet(CaregiverSkill::new);
                if (skill.getId() == null) {
                    skill.setId(UuidV7.next(now));
                    skill.setCaregiverId(caregiver.getId());
                    skill.setSkillCode(skillCode);
                }
                skill.setSource(SkillSource.TESTED);
                skillRepository.save(skill);
            }
        if (passed) {
            VerificationCheck check = new VerificationCheck();
            check.setCaregiverId(caregiver.getId());
            check.setCheckType(CheckType.SKILL_TEST);
            check.setResult("PASS");
            check.setScore(score);
            check.setCheckedBy(accountId);
            check.setCheckedAt(now);
            check.setNote(test.getTestCode() + ":v" + test.getTestVersion());
            checkRepository.save(check);
        }
        Instant retryAfter = passed ? null : now.plus(RETRY_DELAY);
        List<String> badges = passed ? new ArrayList<>(earnedSkills) : List.of();
        return new TestAttemptResponse(attempt.getId(), test.getTestCode(), score, passed, now, retryAfter, badges);
    }

    private Caregiver requireCaregiver(UUID accountId) {
        return caregiverRepository
                .findByAccountId(accountId)
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "CAREGIVER_PROFILE_NOT_FOUND"));
    }

    private List<JsonNode> readQuestions(CaregiverTest test) {
        try {
            List<JsonNode> list = new ArrayList<>();
            objectMapper.readTree(test.getQuestionsJson()).forEach(list::add);
            return list;
        } catch (JacksonException e) {
            throw failure(HttpStatus.INTERNAL_SERVER_ERROR, "TEST_BANK_INVALID");
        }
    }

    private void validateQuestionBank(List<CreateCaregiverTestRequest.Question> questions) {
        if (questions.size() < MIN_BANK_SIZE) throw failure(HttpStatus.BAD_REQUEST, "TEST_BANK_INVALID");
        String topicCode = questions.getFirst().topicCode();
        String skillCode = questions.getFirst().skillCode();
        Set<String> ids = new HashSet<>();
        for (var q : questions) {
            if (!ids.add(q.id())
                    || !topicCode.equals(q.topicCode())
                    || !skillCode.equals(q.skillCode())
                    || q.options().size() < 2
                    || q.options().stream()
                                    .filter(o -> o.id().equals(q.correctOptionId()))
                                    .count()
                            != 1) throw failure(HttpStatus.BAD_REQUEST, "TEST_BANK_INVALID");
            Set<String> optionIds = new HashSet<>();
            for (var o : q.options())
                if (!optionIds.add(o.id())) throw failure(HttpStatus.BAD_REQUEST, "TEST_BANK_INVALID");
        }
    }

    private CaregiverTestQuestionResponse publicQuestion(JsonNode q) {
        List<CaregiverTestQuestionResponse.Option> options = new ArrayList<>();
        q.path("options")
                .forEach(o -> options.add(new CaregiverTestQuestionResponse.Option(
                        o.path("id").asText(), o.path("label").asText())));
        return new CaregiverTestQuestionResponse(
                q.path("id").asText(),
                q.path("topicCode").asText(),
                q.path("prompt").asText(),
                options);
    }

    private CaregiverTestSummaryResponse summary(CaregiverTest test) {
        return new CaregiverTestSummaryResponse(
                test.getTestCode(),
                test.getTestVersion(),
                readQuestions(test).size(),
                test.getPassingScore(),
                test.getTimeLimitMinutes());
    }

    private static BusinessException failure(HttpStatus status, String code) {
        return new BusinessException(status, code, "Không thể thực hiện thao tác bài kiểm tra.");
    }
}
