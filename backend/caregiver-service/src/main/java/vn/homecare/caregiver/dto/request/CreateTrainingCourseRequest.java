package vn.homecare.caregiver.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CreateTrainingCourseRequest(
        @NotBlank String courseCode,
        @NotBlank String title,
        @NotEmpty @Valid List<Lesson> lessons,
        List<String> changedLessonIds) {
    public record Lesson(
            @NotBlank String id,
            @NotBlank String title,
            @NotBlank String contentType,
            @NotBlank String content,
            @NotEmpty @Valid List<Question> questions) {}

    public record Question(
            @NotBlank String id,
            @NotBlank String prompt,
            @NotEmpty @Valid List<Option> options,
            @NotBlank String correctOptionId) {}

    public record Option(@NotBlank String id, @NotBlank String label) {}
}
