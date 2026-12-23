package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.Map;

public record SubmitTestAttemptRequest(@NotEmpty Map<String, String> answers) {}
