package vn.homecare.caregiver.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.caregiver.dto.response.CancellationEvidenceResponse;
import vn.homecare.caregiver.dto.response.CancellationReviewResponse;
import vn.homecare.caregiver.event.ShiftCaregiverCancelledEvent;

public interface CaregiverCancellationService {
    void record(ShiftCaregiverCancelledEvent event, Instant occurredAt);

    boolean canReceive(UUID accountId);

    CancellationEvidenceResponse uploadEvidence(UUID accountId, MultipartFile file);

    List<CancellationReviewResponse> pendingReview();

    CancellationReviewResponse waive(UUID shiftId, UUID adminId);
}
