package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;
import vn.homecare.carerecord.entity.TaskResult;

/** API-SV10-008: Nhật ký nhiệm vụ. */
public record TaskLogResponse(
        UUID id, UUID visitId, UUID careTaskId, TaskResult result, Instant doneAt, String reason, String note) {}
