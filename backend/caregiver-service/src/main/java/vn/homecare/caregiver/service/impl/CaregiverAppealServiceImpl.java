package vn.homecare.caregiver.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.dto.request.DecideCaregiverAppealRequest;
import vn.homecare.caregiver.dto.request.SubmitCaregiverAppealRequest;
import vn.homecare.caregiver.dto.response.CaregiverAppealResponse;
import vn.homecare.caregiver.entity.CaregiverAppeal;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.repository.CaregiverAppealRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.service.CaregiverAppealService;
import vn.homecare.caregiver.service.VerificationService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

@Service
public class CaregiverAppealServiceImpl implements CaregiverAppealService {
    private final CaregiverRepository caregiverRepository;
    private final CaregiverSuspensionRepository suspensionRepository;
    private final CaregiverAppealRepository appealRepository;
    private final AuditEventRecorder audit;
    private final VerificationService verificationService;

    public CaregiverAppealServiceImpl(
            CaregiverRepository caregiverRepository,
            CaregiverSuspensionRepository suspensionRepository,
            CaregiverAppealRepository appealRepository,
            AuditEventRecorder audit,
            VerificationService verificationService) {
        this.caregiverRepository = caregiverRepository;
        this.suspensionRepository = suspensionRepository;
        this.appealRepository = appealRepository;
        this.audit = audit;
        this.verificationService = verificationService;
    }

    @Override
    @Transactional
    public CaregiverAppealResponse submit(UUID accountId, SubmitCaregiverAppealRequest request) {
        var caregiver =
                caregiverRepository.findByAccountId(accountId).orElseThrow(() -> notFound("CAREGIVER_NOT_FOUND"));
        if (caregiver.getStatus() != CaregiverStatus.SUSPENDED && caregiver.getStatus() != CaregiverStatus.REVOKED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CAREGIVER_NOT_SUSPENDED",
                    "Chỉ hồ sơ đang tạm ngưng hoặc thu hồi được gửi kháng nghị.");
        }
        var suspension = suspensionRepository
                .findFirstByCaregiverIdOrderBySuspendedAtDesc(caregiver.getId())
                .orElseThrow(() -> notFound("CAREGIVER_SUSPENSION_NOT_FOUND"));
        if (suspension.getSuspendedAt().plus(Duration.ofDays(14)).isBefore(Instant.now())) {
            throw new BusinessException(HttpStatus.GONE, "APPEAL_WINDOW_EXPIRED", "Đã quá 14 ngày để gửi kháng nghị.");
        }
        if (appealRepository.existsBySuspensionId(suspension.getId())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "APPEAL_ALREADY_SUBMITTED", "Mỗi quyết định chỉ được kháng nghị một lần.");
        }
        String evidence = request.evidenceFileKey();
        if (evidence != null && (evidence.contains("://") || evidence.contains(".."))) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "APPEAL_EVIDENCE_KEY_INVALID",
                    "Tệp minh chứng phải dùng khóa trong bucket riêng.");
        }
        CaregiverAppeal appeal = new CaregiverAppeal();
        appeal.setCaregiverId(caregiver.getId());
        appeal.setSuspensionId(suspension.getId());
        appeal.setReason(request.reason().strip());
        appeal.setEvidenceKey(evidence);
        CaregiverAppeal saved = appealRepository.save(appeal);
        audit.record(
                "CAREGIVER_APPEAL_SUBMITTED",
                "Caregiver",
                caregiver.getId(),
                saved.getId().toString());
        return response(saved);
    }

    @Override
    @Transactional
    public CaregiverAppealResponse decide(UUID appealId, UUID adminId, DecideCaregiverAppealRequest request) {
        CaregiverAppeal appeal =
                appealRepository.findById(appealId).orElseThrow(() -> notFound("CAREGIVER_APPEAL_NOT_FOUND"));
        if (!"PENDING".equals(appeal.getStatus()))
            throw new BusinessException(
                    HttpStatus.CONFLICT, "CAREGIVER_APPEAL_ALREADY_DECIDED", "Kháng nghị này đã được xử lý.");
        var suspension = suspensionRepository
                .findById(appeal.getSuspensionId())
                .orElseThrow(() -> notFound("CAREGIVER_SUSPENSION_NOT_FOUND"));
        if (adminId.equals(suspension.getDecidedBy()))
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "APPEAL_REVIEWER_MUST_DIFFER",
                    "Người xét kháng nghị phải khác người ra quyết định ban đầu.");
        var caregiver = caregiverRepository
                .findById(appeal.getCaregiverId())
                .orElseThrow(() -> notFound("CAREGIVER_NOT_FOUND"));
        appeal.setDecidedBy(adminId);
        appeal.setDecidedAt(Instant.now());
        appeal.setDecisionNote(request.note().strip());
        if (request.approved()) {
            appeal.setStatus("APPROVED");
            verificationService.queuePartnerReapproval(caregiver.getId());
        } else {
            appeal.setStatus("REJECTED");
        }
        CaregiverAppeal saved = appealRepository.save(appeal);
        audit.record(
                "CAREGIVER_APPEAL_DECIDED", "Caregiver", caregiver.getId(), saved.getStatus() + ":" + request.note());
        return response(saved);
    }

    private static CaregiverAppealResponse response(CaregiverAppeal appeal) {
        return new CaregiverAppealResponse(
                appeal.getId(),
                appeal.getStatus(),
                appeal.getCreatedAt(),
                appeal.getDecidedAt(),
                appeal.getDecisionNote());
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy dữ liệu kháng nghị.");
    }
}
