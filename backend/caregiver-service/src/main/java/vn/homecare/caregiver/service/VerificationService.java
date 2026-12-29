package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.caregiver.dto.request.RecordCheckRequest;
import vn.homecare.caregiver.dto.request.RejectVerificationRequest;
import vn.homecare.caregiver.dto.request.ReviewWorkHistoryRequest;
import vn.homecare.caregiver.dto.request.VerificationQueueRequest;
import vn.homecare.caregiver.dto.response.IdentityImageResponse;
import vn.homecare.caregiver.dto.response.VerificationCheckResponse;
import vn.homecare.caregiver.dto.response.VerificationDetailResponse;
import vn.homecare.caregiver.dto.response.VerificationQueueItemResponse;
import vn.homecare.caregiver.dto.response.VerificationStatusResponse;
import vn.homecare.caregiver.dto.response.WorkHistoryReviewResponse;

public interface VerificationService {
    List<VerificationQueueItemResponse> queue(VerificationQueueRequest request);

    VerificationDetailResponse detail(UUID caregiverId);

    IdentityImageResponse readIdentityImage(
            UUID caregiverId, UUID documentId, String side, long expires, String signature);

    VerificationCheckResponse recordCheck(UUID caregiverId, UUID adminId, RecordCheckRequest request);

    VerificationCheckResponse recordLicenseCheck(
            UUID caregiverId, UUID adminId, String source, String result, MultipartFile evidence);

    WorkHistoryReviewResponse reviewWorkHistory(
            UUID caregiverId, UUID workHistoryId, UUID adminId, ReviewWorkHistoryRequest request);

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
