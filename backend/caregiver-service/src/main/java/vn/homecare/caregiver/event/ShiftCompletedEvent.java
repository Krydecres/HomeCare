package vn.homecare.caregiver.event;

import java.util.UUID;

public record ShiftCompletedEvent(UUID shiftId, UUID caregiverId) {}
