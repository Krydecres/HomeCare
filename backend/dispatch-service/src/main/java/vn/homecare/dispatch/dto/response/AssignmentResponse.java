package vn.homecare.dispatch.dto.response;

import java.time.Instant;
import java.util.UUID;

public record AssignmentResponse(UUID shiftId, UUID caregiverId, String status, Instant assignedAt, String reason) {}
