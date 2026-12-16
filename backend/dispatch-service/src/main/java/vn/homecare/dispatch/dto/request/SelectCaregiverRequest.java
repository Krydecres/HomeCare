package vn.homecare.dispatch.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SelectCaregiverRequest(@NotNull UUID caregiverId) {}
