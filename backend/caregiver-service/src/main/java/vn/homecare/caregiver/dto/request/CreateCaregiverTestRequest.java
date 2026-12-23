package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CreateCaregiverTestRequest(
        @NotBlank String testCode,
        @NotEmpty List<Question> questions,
        @Min(80) @Max(100) double passingScore,
        @Min(5) @Max(120) int timeLimitMinutes) {
    public record Question(
            @NotBlank String id,
            @NotBlank String topicCode,
            @NotBlank String prompt,
            @NotEmpty List<Option> options,
            @NotBlank String correctOptionId,
            @NotBlank String skillCode) {}

    public record Option(@NotBlank String id, @NotBlank String label) {}
}
