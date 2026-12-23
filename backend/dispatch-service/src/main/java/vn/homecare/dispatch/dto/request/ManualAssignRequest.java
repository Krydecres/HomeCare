package vn.homecare.dispatch.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ManualAssignRequest(
        @NotNull UUID caregiverId, @NotBlank String reason, boolean caregiverAcceptedByPhone) {}
