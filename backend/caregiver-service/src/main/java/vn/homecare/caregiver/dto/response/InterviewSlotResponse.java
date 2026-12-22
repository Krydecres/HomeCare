package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record InterviewSlotResponse(
        UUID id, UUID caregiverId, Instant startsAt, Instant endsAt, String meetingUrl, String status) {}
