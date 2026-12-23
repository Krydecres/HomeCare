package vn.homecare.dispatch.event;

import java.util.UUID;

public record CaregiverAvailabilityChangedEvent(UUID caregiverId) {}
