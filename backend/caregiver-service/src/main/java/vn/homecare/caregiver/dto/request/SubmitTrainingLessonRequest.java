package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.Map;

public record SubmitTrainingLessonRequest(@NotEmpty Map<String, String> answers) {}
