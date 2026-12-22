package vn.homecare.caregiver.dto.response;

import java.util.List;

public record TrainingCourseResponse(
        String courseCode,
        int version,
        String title,
        List<Lesson> lessons,
        List<String> completedLessonIds,
        boolean completed) {
    public record Lesson(
            String id, String title, String contentType, String content, List<Question> questions, boolean completed) {}

    public record Question(String id, String prompt, List<Option> options) {}

    public record Option(String id, String label) {}
}
