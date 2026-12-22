package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-003: Nhân viên y tế đề xuất sửa care plan. */
public record ProposeCarePlanChangeRequest(
        @NotNull UUID careRecipientId,
        @NotNull Integer newPlanVersion,
        @NotNull String proposedChanges,
        String reason) {}
