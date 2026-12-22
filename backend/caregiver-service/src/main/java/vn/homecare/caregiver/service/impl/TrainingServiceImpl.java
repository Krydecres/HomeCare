package vn.homecare.caregiver.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.caregiver.dto.request.CreateTrainingCourseRequest;
import vn.homecare.caregiver.dto.request.SubmitTrainingLessonRequest;
import vn.homecare.caregiver.dto.response.TrainingCourseResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CheckType;
import vn.homecare.caregiver.entity.TrainingCourse;
import vn.homecare.caregiver.entity.TrainingProgress;
import vn.homecare.caregiver.entity.VerificationCheck;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.TrainingCourseRepository;
import vn.homecare.caregiver.repository.TrainingProgressRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.service.TrainingService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

@Service
public class TrainingServiceImpl implements TrainingService {
    private final CaregiverRepository caregiverRepository;
    private final TrainingCourseRepository courseRepository;
    private final TrainingProgressRepository progressRepository;
    private final VerificationCheckRepository checkRepository;
    private final JsonMapper jsonMapper;
    private final AuditEventRecorder audit;

    public TrainingServiceImpl(
            CaregiverRepository caregiverRepository,
            TrainingCourseRepository courseRepository,
            TrainingProgressRepository progressRepository,
            VerificationCheckRepository checkRepository,
            JsonMapper jsonMapper,
            AuditEventRecorder audit) {
        this.caregiverRepository = caregiverRepository;
        this.courseRepository = courseRepository;
        this.progressRepository = progressRepository;
        this.checkRepository = checkRepository;
        this.jsonMapper = jsonMapper;
        this.audit = audit;
    }

    @Override
    @Transactional
    public List<TrainingCourseResponse> courses(UUID accountId) {
        return courseRepository.findByActiveTrueOrderByCourseCodeAscCourseVersionDesc().stream()
                .map(course -> course(accountId, course.getCourseCode()))
                .toList();
    }

    @Override
    @Transactional
    public TrainingCourseResponse course(UUID accountId, String courseCode) {
        Caregiver caregiver = requireCaregiver(accountId);
        TrainingCourse course = courseRepository
                .findFirstByCourseCodeAndActiveTrueOrderByCourseVersionDesc(courseCode)
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "TRAINING_COURSE_NOT_FOUND"));
        TrainingProgress progress = getOrCreateProgress(caregiver.getId(), course);
        return response(course, progress);
    }

    @Override
    @Transactional
    public TrainingCourseResponse completeLesson(
            UUID accountId, String courseCode, String lessonId, SubmitTrainingLessonRequest request) {
        Caregiver caregiver = requireCaregiver(accountId);
        TrainingCourse course = courseRepository
                .findFirstByCourseCodeAndActiveTrueOrderByCourseVersionDesc(courseCode)
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "TRAINING_COURSE_NOT_FOUND"));
        TrainingProgress progress = getOrCreateProgress(caregiver.getId(), course);
        JsonNode lessons = read(course.getLessonsJson());
        JsonNode lesson = null;
        for (JsonNode candidate : lessons) if (candidate.path("id").asText().equals(lessonId)) lesson = candidate;
        if (lesson == null) throw failure(HttpStatus.NOT_FOUND, "TRAINING_LESSON_NOT_FOUND");
        JsonNode questions = lesson.path("questions");
        if (questions.isEmpty() || !request.answers().keySet().equals(questionIds(questions)))
            throw failure(HttpStatus.BAD_REQUEST, "TRAINING_ANSWERS_INVALID");
        int correct = 0;
        for (JsonNode question : questions) {
            String answer = request.answers().get(question.path("id").asText());
            boolean valid = false;
            for (JsonNode option : question.path("options"))
                if (option.path("id").asText().equals(answer)) valid = true;
            if (!valid) throw failure(HttpStatus.BAD_REQUEST, "TRAINING_ANSWERS_INVALID");
            if (question.path("correctOptionId").asText().equals(answer)) correct++;
        }
        double score = (correct * 100.0) / questions.size();
        if (score < 80)
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "TRAINING_LESSON_NOT_PASSED",
                    "Cần đạt ít nhất 80% câu hỏi để hoàn thành bài học.");
        var completed = new HashSet<>(Arrays.asList(progress.getCompletedLessonIds()));
        completed.add(lessonId);
        progress.setCompletedLessonIds(completed.toArray(String[]::new));
        Map<String, Double> scores = readScores(progress.getLessonScoresJson());
        scores.put(lessonId, score);
        progress.setLessonScoresJson(jsonMapper.writeValueAsString(scores));
        boolean allLessonsDone = lessonIds(lessons).stream().allMatch(completed::contains);
        if (allLessonsDone && progress.getCompletedAt() == null) {
            progress.setCompletedAt(Instant.now());
            VerificationCheck check = new VerificationCheck();
            check.setCaregiverId(caregiver.getId());
            check.setCheckType(CheckType.TRAINING);
            check.setResult("PASS");
            check.setScore(scores.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .average()
                    .orElse(100));
            check.setCheckedBy(accountId);
            check.setCheckedAt(Instant.now());
            check.setNote(courseCode + ":v" + course.getCourseVersion());
            checkRepository.save(check);
            audit.record(
                    "CAREGIVER_TRAINING_COMPLETED",
                    "Caregiver",
                    caregiver.getId(),
                    courseCode + ":v" + course.getCourseVersion());
        }
        progress = progressRepository.save(progress);
        return response(course, progress);
    }

    @Override
    @Transactional
    public TrainingCourseResponse createCourse(CreateTrainingCourseRequest request) {
        validateCourse(request);
        int version = courseRepository
                .findFirstByCourseCodeOrderByCourseVersionDesc(request.courseCode())
                .map(course -> course.getCourseVersion() + 1)
                .orElse(1);
        try {
            courseRepository
                    .findFirstByCourseCodeAndActiveTrueOrderByCourseVersionDesc(request.courseCode())
                    .ifPresent(previous -> previous.setActive(false));
            TrainingCourse course = new TrainingCourse();
            course.setCourseCode(request.courseCode().strip());
            course.setCourseVersion(version);
            course.setTitle(request.title().strip());
            course.setLessonsJson(jsonMapper.writeValueAsString(request.lessons()));
            course.setChangedLessonIds(
                    request.changedLessonIds() == null
                            ? new String[0]
                            : request.changedLessonIds().stream().distinct().toArray(String[]::new));
            return response(courseRepository.save(course), null);
        } catch (JacksonException exception) {
            throw failure(HttpStatus.BAD_REQUEST, "TRAINING_COURSE_INVALID");
        }
    }

    private TrainingProgress getOrCreateProgress(UUID caregiverId, TrainingCourse course) {
        return progressRepository
                .findByCaregiverIdAndCourseCodeAndCourseVersion(
                        caregiverId, course.getCourseCode(), course.getCourseVersion())
                .orElseGet(() -> {
                    TrainingProgress progress = new TrainingProgress();
                    progress.setCaregiverId(caregiverId);
                    progress.setCourseCode(course.getCourseCode());
                    progress.setCourseVersion(course.getCourseVersion());
                    TrainingProgress old = progressRepository
                            .findFirstByCaregiverIdAndCourseCodeOrderByCourseVersionDesc(
                                    caregiverId, course.getCourseCode())
                            .orElse(null);
                    if (old != null) {
                        var carried = new HashSet<>(Arrays.asList(old.getCompletedLessonIds()));
                        carried.removeAll(Arrays.asList(course.getChangedLessonIds()));
                        progress.setCompletedLessonIds(carried.toArray(String[]::new));
                        Map<String, Double> priorScores = readScores(old.getLessonScoresJson());
                        Arrays.asList(course.getChangedLessonIds()).forEach(priorScores::remove);
                        progress.setLessonScoresJson(jsonMapper.writeValueAsString(priorScores));
                    }
                    return progressRepository.save(progress);
                });
    }

    private TrainingCourseResponse response(TrainingCourse course, TrainingProgress progress) {
        JsonNode lessons = read(course.getLessonsJson());
        var completed = progress == null
                ? java.util.Set.<String>of()
                : new HashSet<>(Arrays.asList(progress.getCompletedLessonIds()));
        List<TrainingCourseResponse.Lesson> lessonResponses = new ArrayList<>();
        for (JsonNode lesson : lessons) {
            List<TrainingCourseResponse.Question> questions = new ArrayList<>();
            for (JsonNode question : lesson.path("questions")) {
                List<TrainingCourseResponse.Option> options = new ArrayList<>();
                for (JsonNode option : question.path("options"))
                    options.add(new TrainingCourseResponse.Option(
                            option.path("id").asText(), option.path("label").asText()));
                questions.add(new TrainingCourseResponse.Question(
                        question.path("id").asText(), question.path("prompt").asText(), options));
            }
            String id = lesson.path("id").asText();
            lessonResponses.add(new TrainingCourseResponse.Lesson(
                    id,
                    lesson.path("title").asText(),
                    lesson.path("contentType").asText(),
                    lesson.path("content").asText(),
                    questions,
                    completed.contains(id)));
        }
        return new TrainingCourseResponse(
                course.getCourseCode(),
                course.getCourseVersion(),
                course.getTitle(),
                lessonResponses,
                List.copyOf(completed),
                progress != null && progress.getCompletedAt() != null);
    }

    private void validateCourse(CreateTrainingCourseRequest request) {
        var ids = new HashSet<String>();
        for (var lesson : request.lessons()) {
            if (!ids.add(lesson.id()) || lesson.questions().isEmpty())
                throw failure(HttpStatus.BAD_REQUEST, "TRAINING_COURSE_INVALID");
            var qids = new HashSet<String>();
            for (var question : lesson.questions()) {
                if (!qids.add(question.id())
                        || question.options().size() < 2
                        || question.options().stream()
                                        .filter(o -> o.id().equals(question.correctOptionId()))
                                        .count()
                                != 1) throw failure(HttpStatus.BAD_REQUEST, "TRAINING_COURSE_INVALID");
            }
        }
        if (request.changedLessonIds() != null && !ids.containsAll(request.changedLessonIds()))
            throw failure(HttpStatus.BAD_REQUEST, "TRAINING_CHANGED_LESSONS_INVALID");
    }

    private Caregiver requireCaregiver(UUID accountId) {
        return caregiverRepository
                .findByAccountId(accountId)
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "CAREGIVER_PROFILE_NOT_FOUND"));
    }

    private JsonNode read(String json) {
        try {
            return jsonMapper.readTree(json);
        } catch (JacksonException e) {
            throw failure(HttpStatus.INTERNAL_SERVER_ERROR, "TRAINING_COURSE_INVALID");
        }
    }

    private Map<String, Double> readScores(String json) {
        try {
            return jsonMapper.readValue(json, new tools.jackson.core.type.TypeReference<Map<String, Double>>() {});
        } catch (JacksonException e) {
            throw failure(HttpStatus.INTERNAL_SERVER_ERROR, "TRAINING_PROGRESS_INVALID");
        }
    }

    private static java.util.Set<String> questionIds(JsonNode questions) {
        var ids = new HashSet<String>();
        questions.forEach(q -> ids.add(q.path("id").asText()));
        return ids;
    }

    private static List<String> lessonIds(JsonNode lessons) {
        var ids = new ArrayList<String>();
        lessons.forEach(l -> ids.add(l.path("id").asText()));
        return ids;
    }

    private static BusinessException failure(HttpStatus status, String code) {
        return new BusinessException(status, code, "Không thể thực hiện thao tác đào tạo.");
    }
}
