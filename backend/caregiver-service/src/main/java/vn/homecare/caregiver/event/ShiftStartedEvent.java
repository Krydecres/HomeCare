package vn.homecare.caregiver.event;

import java.util.UUID;

public record ShiftStartedEvent(UUID shiftId, UUID caregiverId) {}
