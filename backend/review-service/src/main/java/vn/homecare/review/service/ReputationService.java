package vn.homecare.review.service;

import java.util.UUID;
import vn.homecare.review.dto.response.ReputationScoreResponse;

public interface ReputationService {
    ReputationScoreResponse recalculate(UUID caregiverId, String triggerReason);

    ReputationScoreResponse getScore(UUID caregiverId);
}
