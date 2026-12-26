package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.RecordCheckRequest;
import vn.homecare.caregiver.dto.request.RejectVerificationRequest;
import vn.homecare.caregiver.dto.request.VerificationQueueRequest;
import vn.homecare.caregiver.dto.response.VerificationCheckResponse;
import vn.homecare.caregiver.dto.response.VerificationDetailResponse;
import vn.homecare.caregiver.dto.response.VerificationQueueItemResponse;
import vn.homecare.caregiver.dto.response.VerificationStatusResponse;

public interface VerificationService {
    List<VerificationQueueItemResponse> queue(VerificationQueueRequest request);

    VerificationDetailResponse detail(UUID caregiverId);

    VerificationCheckResponse recordCheck(UUID caregiverId, UUID adminId, RecordCheckRequest request);

    VerificationStatusResponse forwardToPartner(UUID caregiverId, UUID adminId);

    VerificationStatusResponse reject(UUID caregiverId, UUID adminId, RejectVerificationRequest request);

    void suspend(
            UUID caregiverId,
            UUID adminId,
            String reason,
            boolean permanent,
            java.time.Instant until,
            boolean paymentDispute);

    void queuePartnerReapproval(UUID caregiverId);

    void reviewExpiredSuspensions();
}
