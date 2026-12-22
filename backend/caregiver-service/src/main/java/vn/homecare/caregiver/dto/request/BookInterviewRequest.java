package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record BookInterviewRequest(@NotNull UUID slotId) {}
