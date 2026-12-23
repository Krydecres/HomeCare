package vn.homecare.caregiver.event;

import java.util.UUID;

public record ReviewSubmittedEvent(UUID reviewId, UUID caregiverId, double score) {}
