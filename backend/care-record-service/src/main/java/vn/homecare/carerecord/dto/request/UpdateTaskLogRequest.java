package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;
import vn.homecare.carerecord.entity.TaskResult;

/** API-SV10-008: Tick công việc / lý do không làm. */
public record UpdateTaskLogRequest(
        @NotNull UUID visitId,
        @NotNull UUID careTaskId,
        @NotNull TaskResult result,
        String reason,
        String note,
        Instant doneAt) {}
