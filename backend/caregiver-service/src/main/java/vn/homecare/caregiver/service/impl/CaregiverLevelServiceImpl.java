package vn.homecare.caregiver.service.impl;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverLevel;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.repository.WorkHistoryRepository;
import vn.homecare.caregiver.service.CaregiverLevelService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

@Service
public class CaregiverLevelServiceImpl implements CaregiverLevelService {
    private final CaregiverRepository caregiverRepository;
    private final WorkHistoryRepository workHistoryRepository;
    private final VerificationDocumentRepository documentRepository;
    private final AuditEventRecorder audit;

    public CaregiverLevelServiceImpl(
            CaregiverRepository caregiverRepository,
            WorkHistoryRepository workHistoryRepository,
            VerificationDocumentRepository documentRepository,
            AuditEventRecorder audit) {
        this.caregiverRepository = caregiverRepository;
        this.workHistoryRepository = workHistoryRepository;
        this.documentRepository = documentRepository;
        this.audit = audit;
    }

    @Override
    @Transactional
    public void recordCompletedShift(UUID caregiverId) {
        Caregiver caregiver = requireCaregiver(caregiverId);
        caregiver.setCompletedShiftCount(caregiver.getCompletedShiftCount() + 1);
        if (caregiver.isProbation()
                && caregiver.getCompletedShiftCount() >= 3
                && caregiver.getRatingAverage() >= 4.5
                && caregiver.getConfirmedComplaintCount() == 0) {
            caregiver.setProbation(false);
        }
        caregiverRepository.save(caregiver);
        recalculate(caregiver);
    }

    @Override
    @Transactional
    public void recordReview(UUID caregiverId, double score) {
        if (score < 1 || score > 5)
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "REVIEW_SCORE_INVALID", "Điểm đánh giá phải từ 1 đến 5.");
        Caregiver caregiver = requireCaregiver(caregiverId);
        int newCount = caregiver.getReviewCount() + 1;
        caregiver.setRatingAverage((caregiver.getRatingAverage() * caregiver.getReviewCount() + score) / newCount);
        caregiver.setReviewCount(newCount);
        caregiverRepository.save(caregiver);
        recalculate(caregiver);
    }

    @Override
    @Transactional
    public void recordClosedIncident(UUID caregiverId, boolean caregiverAtFault) {
        if (!caregiverAtFault) return;
        Caregiver caregiver = requireCaregiver(caregiverId);
        caregiver.setConfirmedComplaintCount(caregiver.getConfirmedComplaintCount() + 1);
        caregiver.setReputationScore(Math.max(0, caregiver.getReputationScore() - 10));
        caregiverRepository.save(caregiver);
        recalculate(caregiver);
    }

    @Override
    @Transactional
    public void recalculateAll() {
        caregiverRepository.findAll().stream()
                .filter(c -> c.getStatus() == CaregiverStatus.ACTIVE)
                .forEach(this::recalculate);
    }

    private void recalculate(Caregiver caregiver) {
        if (caregiver.getLevel() == CaregiverLevel.C5) return;
        long verifiedMonths = workHistoryRepository.findByCaregiverId(caregiver.getId()).stream()
                .filter(h -> "VERIFIED".equals(h.getVerified()))
                .mapToLong(h -> ChronoUnit.MONTHS.between(
                        h.getFromDate(), h.getToDate() == null ? LocalDate.now() : h.getToDate()))
                .sum();
        boolean specializedCertificate = documentRepository.existsByCaregiverIdAndDocumentTypeAndStatus(
                caregiver.getId(), DocumentType.CERTIFICATE, DocumentStatus.VERIFIED);
        CaregiverLevel next = verifiedMonths >= 60 && specializedCertificate
                ? CaregiverLevel.C4
                : verifiedMonths >= 24 && caregiver.getCompletedShiftCount() >= 100
                        ? CaregiverLevel.C3
                        : caregiver.getCompletedShiftCount() >= 20 && caregiver.getRatingAverage() >= 4.5
                                ? CaregiverLevel.C2
                                : CaregiverLevel.C1;
        if (caregiver.getConfirmedComplaintCount() > 0
                && next.ordinal() > caregiver.getLevel().ordinal()) {
            next = caregiver.getLevel();
        }
        if (next != caregiver.getLevel()) {
            CaregiverLevel previous = caregiver.getLevel();
            caregiver.setLevel(next);
            caregiverRepository.save(caregiver);
            audit.record("CAREGIVER_LEVEL_CHANGED", "Caregiver", caregiver.getId(), previous + "->" + next);
        }
    }

    private Caregiver requireCaregiver(UUID caregiverId) {
        return caregiverRepository
                .findById(caregiverId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CAREGIVER_NOT_FOUND", "Không tìm thấy hồ sơ nhân viên."));
    }
}
