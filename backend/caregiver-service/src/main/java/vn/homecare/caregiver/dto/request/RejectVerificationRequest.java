package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record RejectVerificationRequest(@NotBlank String reason, Map<String, String> itemReasons) {}
