package vn.homecare.caregiver.event;

import java.util.UUID;

public record IncidentClosedEvent(UUID incidentId, UUID caregiverId, boolean caregiverAtFault) {}
