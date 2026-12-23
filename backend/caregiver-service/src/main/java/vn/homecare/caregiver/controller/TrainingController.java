package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.CreateTrainingCourseRequest;
import vn.homecare.caregiver.dto.request.SubmitTrainingLessonRequest;
import vn.homecare.caregiver.dto.response.TrainingCourseResponse;
import vn.homecare.caregiver.service.TrainingService;

@RestController
@RequestMapping("/api/v1/caregivers")
public class TrainingController {
    private final TrainingService trainingService;

    public TrainingController(TrainingService trainingService) {
        this.trainingService = trainingService;
    }

    @GetMapping("/training-courses")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public List<TrainingCourseResponse> courses(@AuthenticationPrincipal Jwt jwt) {
        return trainingService.courses(accountId(jwt));
    }

    @GetMapping("/me/training-courses/{courseCode}")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public TrainingCourseResponse course(@AuthenticationPrincipal Jwt jwt, @PathVariable String courseCode) {
        return trainingService.course(accountId(jwt), courseCode);
    }

    @PostMapping("/me/training-courses/{courseCode}/lessons/{lessonId}/completion")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public TrainingCourseResponse completeLesson(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String courseCode,
            @PathVariable String lessonId,
            @Valid @RequestBody SubmitTrainingLessonRequest request) {
        return trainingService.completeLesson(accountId(jwt), courseCode, lessonId, request);
    }

    @PostMapping("/admin/training-courses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TrainingCourseResponse createCourse(@Valid @RequestBody CreateTrainingCourseRequest request) {
        return trainingService.createCourse(request);
    }

    private static UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return UUID.fromString(id == null ? jwt.getSubject() : id);
    }
}
