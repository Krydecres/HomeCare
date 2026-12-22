package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV10-003: Đề xuất sửa care plan. */
public record CarePlanProposalResponse(
        UUID proposalId, UUID careRecipientId, Integer newPlanVersion, String status, Instant createdAt) {}
