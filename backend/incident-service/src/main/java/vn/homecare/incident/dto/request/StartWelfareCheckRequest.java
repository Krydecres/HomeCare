package vn.homecare.incident.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV14-008: Bắt đầu kiểm tra an toàn. */
public record StartWelfareCheckRequest(
        @NotNull UUID careRecipientId, @NotNull String reason, UUID assigneeId) {}
