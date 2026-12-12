package vn.homecare.notification.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV12-006 (US-11-004): call the other participant of a shift without seeing the number. */
public record RequestMaskedCallRequest(@NotNull UUID shiftId) {}
