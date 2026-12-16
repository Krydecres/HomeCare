package vn.homecare.caregiver.service;

import java.util.UUID;

public interface CaregiverLevelService {
    void recordCompletedShift(UUID caregiverId);

    void recordReview(UUID caregiverId, double score);

    void recordClosedIncident(UUID caregiverId, boolean caregiverAtFault);

    void recalculateAll();
}
