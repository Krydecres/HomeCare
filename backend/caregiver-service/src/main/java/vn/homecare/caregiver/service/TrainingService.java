package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.CreateTrainingCourseRequest;
import vn.homecare.caregiver.dto.request.SubmitTrainingLessonRequest;
import vn.homecare.caregiver.dto.response.TrainingCourseResponse;

public interface TrainingService {
    List<TrainingCourseResponse> courses(UUID accountId);

    TrainingCourseResponse course(UUID accountId, String courseCode);

    TrainingCourseResponse completeLesson(
            UUID accountId, String courseCode, String lessonId, SubmitTrainingLessonRequest request);

    TrainingCourseResponse createCourse(CreateTrainingCourseRequest request);
}
