package vn.homecare.dispatch.event;

import java.util.UUID;

public record CareNoShowDetectedEvent(UUID shiftId) {}
