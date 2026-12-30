package vn.homecare.caregiver.service.impl;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.caregiver.dto.response.CancellationEvidenceResponse;
import vn.homecare.caregiver.dto.response.CancellationReviewResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverCancellation;
import vn.homecare.caregiver.event.ShiftCaregiverCancelledEvent;
import vn.homecare.caregiver.repository.CaregiverCancellationRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.service.CaregiverCancellationService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.common.storage.FileStorageService;

@Service
public class CaregiverCancellationServiceImpl implements CaregiverCancellationService {
    private static final int LATE_PENALTY_POINTS = 5; // OQ-056
    private final CaregiverRepository caregiverRepository;
    private final CaregiverCancellationRepository cancellationRepository;
    private final FileStorageService fileStorage;
    private final AuditEventRecorder audit;
    private final String privateBucket;

    public CaregiverCancellationServiceImpl(
            CaregiverRepository caregiverRepository,
            CaregiverCancellationRepository cancellationRepository,
            FileStorageService fileStorage,
            AuditEventRecorder audit,
            @Value("${homecare.storage.bucket:homecare-private}") String privateBucket) {
        this.caregiverRepository = caregiverRepository;
        this.cancellationRepository = cancellationRepository;
        this.fileStorage = fileStorage;
        this.audit = audit;
        this.privateBucket = privateBucket;
    }

    @Override
    @Transactional
    public void record(ShiftCaregiverCancelledEvent event, Instant occurredAt) {
        if (cancellationRepository.findByShiftId(event.shiftId()).isPresent()) return;
        Caregiver caregiver = caregiverRepository
                .findByAccountId(event.caregiverAccountId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CAREGIVER_NOT_FOUND", "Không tìm thấy hồ sơ nhân viên."));
        String ownedEvidence = event.evidenceKey() != null
                        && event.evidenceKey().startsWith("caregivers/" + caregiver.getId() + "/cancellations/")
                ? event.evidenceKey()
                : null;
        CaregiverCancellation cancellation = new CaregiverCancellation();
        cancellation.setShiftId(event.shiftId());
        cancellation.setCaregiverId(caregiver.getId());
        cancellation.setCancelledAt(occurredAt);
        cancellation.setLate(event.lateCancellation());
        cancellation.setReason("CAREGIVER_CANCELLED");
        cancellation.setEvidenceKey(ownedEvidence);
        cancellationRepository.save(cancellation);
        if (event.lateCancellation()) {
            caregiver.setReputationScore(Math.max(0, caregiver.getReputationScore() - LATE_PENALTY_POINTS));
            List<CaregiverCancellation> recent = cancellationRepository
                    .findByCaregiverIdAndLateTrueAndWaivedAtIsNullAndCancelledAtAfter(
                            caregiver.getId(), occurredAt.minus(Duration.ofDays(30)))
                    .stream()
                    .filter(item -> !item.getCancelledAt().isAfter(occurredAt))
                    .toList();
            if (recent.size() >= 3) {
                Instant until = occurredAt.plus(Duration.ofDays(7));
                if (caregiver.getCancellationBlockedUntil() == null
                        || caregiver.getCancellationBlockedUntil().isBefore(until)) {
                    caregiver.setCancellationBlockedUntil(until);
                }
            }
            caregiverRepository.save(caregiver);
        }
        audit.record("CAREGIVER_SHIFT_CANCELLED", "Caregiver", caregiver.getId(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canReceive(UUID accountId) {
        return caregiverRepository
                .findByAccountId(accountId)
                .map(caregiver -> caregiver.getCancellationBlockedUntil() == null
                        || !caregiver.getCancellationBlockedUntil().isAfter(Instant.now()))
                .orElse(false);
    }

    @Override
    public CancellationEvidenceResponse uploadEvidence(UUID accountId, MultipartFile file) {
        Caregiver caregiver = caregiverRepository
                .findByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CAREGIVER_NOT_FOUND", "Không tìm thấy hồ sơ nhân viên."));
        if (file == null
                || file.isEmpty()
                || file.getSize() > 10L * 1024 * 1024
                || !List.of("application/pdf", "image/png", "image/jpeg").contains(file.getContentType())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "CANCELLATION_EVIDENCE_INVALID",
                    "Minh chứng phải là PDF, PNG hoặc JPEG tối đa 10 MB.");
        }
        String extension = switch (file.getContentType()) {
            case "application/pdf" -> ".pdf";
            case "image/png" -> ".png";
            default -> ".jpg";
        };
        String key = "caregivers/" + caregiver.getId() + "/cancellations/" + UuidV7.next(Instant.now()) + extension;
        try {
            fileStorage.put(privateBucket, key, file.getBytes(), file.getContentType());
        } catch (IOException | RuntimeException exception) {
            throw new BusinessException(
                    HttpStatus.BAD_GATEWAY, "CANCELLATION_EVIDENCE_UPLOAD_FAILED", "Chưa lưu được minh chứng.");
        }
        return new CancellationEvidenceResponse(key);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CancellationReviewResponse> pendingReview() {
        return cancellationRepository.findByLateTrueAndWaivedAtIsNullAndEvidenceKeyIsNotNull().stream()
                .map(this::response)
                .toList();
    }

    @Override
    @Transactional
    public CancellationReviewResponse waive(UUID shiftId, UUID adminId) {
        CaregiverCancellation cancellation = cancellationRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CANCELLATION_NOT_FOUND", "Không tìm thấy lần hủy ca."));
        if (cancellation.getEvidenceKey() == null || !cancellation.isLate()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "CANCELLATION_EVIDENCE_REQUIRED", "Cần minh chứng cho ca hủy muộn.");
        }
        if (cancellation.getWaivedAt() != null) return response(cancellation);
        Instant now = Instant.now();
        cancellation.setWaivedAt(now);
        cancellation.setWaivedBy(adminId);
        cancellationRepository.save(cancellation);
        Caregiver caregiver =
                caregiverRepository.findById(cancellation.getCaregiverId()).orElseThrow();
        caregiver.setReputationScore(Math.min(100, caregiver.getReputationScore() + LATE_PENALTY_POINTS));
        List<CaregiverCancellation> recent =
                cancellationRepository.findByCaregiverIdAndLateTrueAndWaivedAtIsNullAndCancelledAtAfter(
                        caregiver.getId(), now.minus(Duration.ofDays(30)));
        if (recent.size() < 3) caregiver.setCancellationBlockedUntil(null);
        else {
            Instant third = recent.stream()
                    .sorted(Comparator.comparing(CaregiverCancellation::getCancelledAt)
                            .reversed())
                    .skip(2)
                    .findFirst()
                    .orElseThrow()
                    .getCancelledAt();
            caregiver.setCancellationBlockedUntil(third.plus(Duration.ofDays(7)));
        }
        caregiverRepository.save(caregiver);
        audit.record("CAREGIVER_CANCELLATION_PENALTY_WAIVED", "Caregiver", caregiver.getId(), null);
        return response(cancellation);
    }

    private CancellationReviewResponse response(CaregiverCancellation cancellation) {
        String url = cancellation.getEvidenceKey() == null
                ? null
                : fileStorage.presignedGetUrl(privateBucket, cancellation.getEvidenceKey(), Duration.ofMinutes(10));
        return new CancellationReviewResponse(
                cancellation.getShiftId(),
                cancellation.getCaregiverId(),
                cancellation.getCancelledAt(),
                cancellation.isLate(),
                url,
                cancellation.getWaivedAt());
    }
}
