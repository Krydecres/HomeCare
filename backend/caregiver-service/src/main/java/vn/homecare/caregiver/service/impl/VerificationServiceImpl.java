package vn.homecare.caregiver.service.impl;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.dto.request.RecordCheckRequest;
import vn.homecare.caregiver.dto.request.RejectVerificationRequest;
import vn.homecare.caregiver.dto.request.ReviewWorkHistoryRequest;
import vn.homecare.caregiver.dto.request.VerificationQueueRequest;
import vn.homecare.caregiver.dto.response.IdentityImageResponse;
import vn.homecare.caregiver.dto.response.VerificationCheckResponse;
import vn.homecare.caregiver.dto.response.VerificationDetailResponse;
import vn.homecare.caregiver.dto.response.VerificationDocumentResponse;
import vn.homecare.caregiver.dto.response.VerificationQueueItemResponse;
import vn.homecare.caregiver.dto.response.VerificationStatusResponse;
import vn.homecare.caregiver.dto.response.WorkHistoryReviewResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.CheckType;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.StaffAffiliation;
import vn.homecare.caregiver.entity.VerificationCheck;
import vn.homecare.caregiver.entity.VerificationDocument;
import vn.homecare.caregiver.entity.WorkHistory;
import vn.homecare.caregiver.mapper.CaregiverMapper;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.repository.StaffAffiliationRepository;
import vn.homecare.caregiver.repository.TrainingCourseRepository;
import vn.homecare.caregiver.repository.TrainingProgressRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.repository.WorkHistoryRepository;
import vn.homecare.caregiver.security.IdentityImageCipher;
import vn.homecare.caregiver.service.VerificationService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.common.storage.FileStorageService;

@Service
public class VerificationServiceImpl implements VerificationService {
    private final CaregiverRepository caregiverRepository;
    private final VerificationDocumentRepository documentRepository;
    private final VerificationCheckRepository checkRepository;
    private final CaregiverSkillRepository skillRepository;
    private final CaregiverMapper caregiverMapper;
    private final AuditEventRecorder audit;
    private final OutboxEventRecorder outbox;
    private final IdentityRoleClient identityRoleClient;
    private final CaregiverSuspensionRepository suspensionRepository;
    private final FileStorageService fileStorage;
    private final IdentityImageCipher identityImageCipher;
    private final String privateBucket;
    private final WorkHistoryRepository workHistoryRepository;
    private final StaffAffiliationRepository affiliationRepository;
    private final TrainingCourseRepository trainingCourseRepository;
    private final TrainingProgressRepository trainingProgressRepository;

    public VerificationServiceImpl(
            CaregiverRepository caregiverRepository,
            VerificationDocumentRepository documentRepository,
            VerificationCheckRepository checkRepository,
            CaregiverSkillRepository skillRepository,
            CaregiverMapper caregiverMapper,
            AuditEventRecorder audit,
            OutboxEventRecorder outbox,
            IdentityRoleClient identityRoleClient,
            CaregiverSuspensionRepository suspensionRepository,
            FileStorageService fileStorage,
            IdentityImageCipher identityImageCipher,
            @Value("${homecare.storage.bucket:homecare-private}") String privateBucket,
            WorkHistoryRepository workHistoryRepository,
            StaffAffiliationRepository affiliationRepository,
            TrainingCourseRepository trainingCourseRepository,
            TrainingProgressRepository trainingProgressRepository) {
        this.caregiverRepository = caregiverRepository;
        this.documentRepository = documentRepository;
        this.checkRepository = checkRepository;
        this.skillRepository = skillRepository;
        this.caregiverMapper = caregiverMapper;
        this.audit = audit;
        this.outbox = outbox;
        this.identityRoleClient = identityRoleClient;
        this.suspensionRepository = suspensionRepository;
        this.fileStorage = fileStorage;
        this.identityImageCipher = identityImageCipher;
        this.privateBucket = privateBucket;
        this.workHistoryRepository = workHistoryRepository;
        this.affiliationRepository = affiliationRepository;
        this.trainingCourseRepository = trainingCourseRepository;
        this.trainingProgressRepository = trainingProgressRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<VerificationQueueItemResponse> queue(VerificationQueueRequest request) {
        int page = Math.max(0, request.page());
        int size = Math.min(Math.max(request.size(), 1), 100);
        return caregiverRepository.findAll().stream()
                .filter(c -> c.getStatus() == CaregiverStatus.PENDING_VERIFICATION
                        || c.getStatus() == CaregiverStatus.NEEDS_MORE_INFORMATION
                        || c.getLicenseRecheckDueAt() != null)
                .filter(c -> request.status() == null
                        || c.getStatus().name().equalsIgnoreCase(request.status())
                        || (c.getLicenseRecheckDueAt() != null
                                && "LICENSE_RECHECK_DUE".equalsIgnoreCase(request.status())))
                .filter(c -> request.caregiverType() == null
                        || c.getCaregiverType().name().equalsIgnoreCase(request.caregiverType()))
                .sorted(java.util.Comparator.comparing(Caregiver::getCreatedAt))
                .skip((long) page * size)
                .limit(size)
                .map(c -> new VerificationQueueItemResponse(
                        c.getId(),
                        maskName(c.getFullName()),
                        c.getCaregiverType().name(),
                        c.getLicenseRecheckDueAt() == null ? c.getStatus().name() : "LICENSE_RECHECK_DUE",
                        c.getLicenseRecheckDueAt() == null ? c.getCreatedAt() : c.getLicenseRecheckDueAt(),
                        waitingBusinessDays(
                                c.getLicenseRecheckDueAt() == null ? c.getCreatedAt() : c.getLicenseRecheckDueAt(),
                                Instant.now())))
                .toList();
    }

    @Override
    @Transactional
    public VerificationDetailResponse detail(UUID caregiverId) {
        Caregiver caregiver = requireCaregiver(caregiverId);
        List<VerificationDocumentResponse> docs = documentRepository.findByCaregiverId(caregiverId).stream()
                .map(d -> new VerificationDocumentResponse(
                        d.getId(),
                        d.getDocumentType().name(),
                        d.getStatus().name(),
                        documentLink(caregiverId, d, false),
                        maskDocumentNumber(d.getDocumentNumber()),
                        d.getIssuedAt(),
                        d.getExpiresAt(),
                        d.getRejectReason(),
                        documentLink(caregiverId, d, true),
                        d.getIssuingAuthority(),
                        d.getScopeServiceCodes() == null
                                ? List.of()
                                : List.of(d.getScopeServiceCodes().split(",")),
                        d.getDegreeSchool(),
                        d.getDegreeMajor(),
                        d.getGraduationYear()))
                .toList();
        List<VerificationCheckResponse> checks = checkRepository.findByCaregiverId(caregiverId).stream()
                .map(this::licenseCheckResponse)
                .toList();
        audit.record(
                "CAREGIVER_VERIFICATION_DOCUMENTS_VIEWED",
                "Caregiver",
                caregiverId,
                "Short-lived private links issued to admin");
        return new VerificationDetailResponse(
                caregiverId,
                caregiverMapper.toProfile(
                        caregiver,
                        skillRepository.findByCaregiverId(caregiverId),
                        workHistoryRepository.findByCaregiverId(caregiverId)),
                docs,
                checks,
                checklist(caregiver, docs, checks),
                workHistoryRepository.findByCaregiverId(caregiverId).stream()
                        .map(this::workHistoryReviewResponse)
                        .toList());
    }

    private String documentLink(UUID caregiverId, VerificationDocument document, boolean back) {
        String key = back ? document.getBackFileKey() : document.getFileKey();
        if (key == null || key.startsWith("deleted/")) return null;
        if (key.endsWith(".enc")) {
            return identityImageCipher.signedUrl(
                    caregiverId,
                    document.getId(),
                    back ? "back" : "front",
                    Instant.now().plus(Duration.ofMinutes(10)));
        }
        return fileStorage.presignedGetUrl(privateBucket, key, Duration.ofMinutes(10));
    }

    @Override
    @Transactional(readOnly = true)
    public IdentityImageResponse readIdentityImage(
            UUID caregiverId, UUID documentId, String side, long expires, String signature) {
        if (!("front".equals(side) || "back".equals(side))
                || expires > Instant.now().plus(Duration.ofMinutes(10)).getEpochSecond()
                || !identityImageCipher.validSignature(caregiverId, documentId, side, expires, signature)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "IDENTITY_IMAGE_LINK_INVALID", "Liên kết ảnh không hợp lệ hoặc đã hết hạn.");
        }
        VerificationDocument document = documentRepository
                .findById(documentId)
                .filter(item -> item.getCaregiverId().equals(caregiverId))
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "IDENTITY_IMAGE_NOT_FOUND", "Không tìm thấy ảnh."));
        if (!List.of(DocumentType.IDENTITY_FRONT, DocumentType.IDENTITY_BACK, DocumentType.SELFIE)
                .contains(document.getDocumentType())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "IDENTITY_IMAGE_NOT_FOUND", "Không tìm thấy ảnh.");
        }
        String key = "back".equals(side) ? document.getBackFileKey() : document.getFileKey();
        if (key == null || !key.endsWith(".enc")) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "IDENTITY_IMAGE_NOT_FOUND", "Không tìm thấy ảnh.");
        }
        byte[] content = identityImageCipher.decrypt(fileStorage.get(privateBucket, key));
        audit.record(
                "CAREGIVER_IDENTITY_IMAGE_VIEWED", "Caregiver", caregiverId, "Admin viewed encrypted identity image");
        return new IdentityImageResponse(content, key.endsWith(".png.enc") ? "image/png" : "image/jpeg");
    }

    @Override
    @Transactional
    public WorkHistoryReviewResponse reviewWorkHistory(
            UUID caregiverId, UUID workHistoryId, UUID adminId, ReviewWorkHistoryRequest request) {
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getAccountId().equals(adminId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN", "Không được tự kiểm tra hồ sơ của chính mình.");
        }
        WorkHistory history = workHistoryRepository
                .findById(workHistoryId)
                .filter(item -> item.getCaregiverId().equals(caregiverId))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "WORK_HISTORY_NOT_FOUND", "Không tìm thấy kinh nghiệm công tác."));
        if (request == null
                || request.result() == null
                || !List.of("VERIFIED", "UNVERIFIABLE").contains(request.result())
                || request.evidenceValid() == null
                || !validReferenceCall(request.firstReference())
                || !validReferenceCall(request.secondReference())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "REFERENCE_REVIEW_INVALID", "Cần ghi đủ kết quả theo mẫu bốn câu.");
        }
        boolean confirmed = (hasReferenceContact(history.getReferenceOneName(), history.getReferenceOnePhone())
                        && confirmsWork(request.firstReference()))
                || (hasReferenceContact(history.getReferenceTwoName(), history.getReferenceTwoPhone())
                        && confirmsWork(request.secondReference()));
        if ("VERIFIED".equals(request.result())
                && (history.getDocumentKey() == null || !request.evidenceValid() || !confirmed)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "WORK_HISTORY_EVIDENCE_INCOMPLETE",
                    "Cần giấy tờ hợp lệ và ít nhất một người xác nhận thời gian, vị trí.");
        }
        if ("UNVERIFIABLE".equals(request.result())
                && history.getDocumentKey() != null
                && request.evidenceValid()
                && confirmed) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "WORK_HISTORY_RESULT_MISMATCH",
                    "Kết quả không khớp với giấy tờ và cuộc gọi tham chiếu.");
        }
        try {
            history.setReferenceReview(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(request));
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "REFERENCE_REVIEW_INVALID", "Không đọc được kết quả tham chiếu.");
        }
        history.setVerified(request.result());
        history.setReviewedBy(adminId);
        history.setReviewedAt(Instant.now());
        WorkHistory saved = workHistoryRepository.save(history);
        audit.record("CAREGIVER_WORK_HISTORY_REVIEWED", "WorkHistory", saved.getId(), request.result());
        return workHistoryReviewResponse(saved);
    }

    private static boolean validReferenceCall(ReviewWorkHistoryRequest.ReferenceCall call) {
        if (call == null
                || call.outcome() == null
                || !List.of("CONFIRMED", "NOT_CONFIRMED", "UNREACHABLE").contains(call.outcome())) return false;
        if ("UNREACHABLE".equals(call.outcome())) return true;
        return call.employmentDatesConfirmed() != null
                && call.positionConfirmed() != null
                && call.dutiesConfirmed() != null
                && call.wouldRehire() != null;
    }

    private static boolean confirmsWork(ReviewWorkHistoryRequest.ReferenceCall call) {
        return "CONFIRMED".equals(call.outcome())
                && Boolean.TRUE.equals(call.employmentDatesConfirmed())
                && Boolean.TRUE.equals(call.positionConfirmed());
    }

    private static boolean hasReferenceContact(String name, String phone) {
        return name != null && !name.isBlank() && phone != null && !phone.isBlank();
    }

    private WorkHistoryReviewResponse workHistoryReviewResponse(WorkHistory history) {
        ReviewWorkHistoryRequest review = null;
        if (history.getReferenceReview() != null) {
            try {
                review = new com.fasterxml.jackson.databind.ObjectMapper()
                        .readValue(history.getReferenceReview(), ReviewWorkHistoryRequest.class);
            } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
                throw new BusinessException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "REFERENCE_REVIEW_UNREADABLE",
                        "Không đọc được kết quả tham chiếu đã lưu.");
            }
        }
        String evidenceUrl = history.getDocumentKey() == null
                ? null
                : fileStorage.presignedGetUrl(privateBucket, history.getDocumentKey(), Duration.ofMinutes(10));
        return new WorkHistoryReviewResponse(
                history.getId(),
                history.getOrganization(),
                history.getPosition(),
                history.getFromDate(),
                history.getToDate(),
                history.getVerified(),
                history.getEvidenceType(),
                evidenceUrl,
                history.getReferenceOneName(),
                history.getReferenceOnePhone(),
                history.getReferenceOneTitle(),
                history.getReferenceOneRelation(),
                history.getReferenceTwoName(),
                history.getReferenceTwoPhone(),
                history.getReferenceTwoTitle(),
                history.getReferenceTwoRelation(),
                review,
                history.getReviewedBy(),
                history.getReviewedAt());
    }

    @Override
    @Transactional
    public VerificationCheckResponse recordCheck(UUID caregiverId, UUID adminId, RecordCheckRequest request) {
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getAccountId().equals(adminId))
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN", "Không được tự kiểm tra hồ sơ của chính mình.");
        CheckType type = parseCheckType(request.checkType());
        String result = request.result().toUpperCase(java.util.Locale.ROOT);
        if ((type == CheckType.CRIMINAL_RECORD || type == CheckType.HEALTH_CERTIFICATE)
                && !result.equals("PASS")
                && !result.equals("FAIL")) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "CHECK_RESULT_INVALID", "Kết quả kiểm tra phải là PASS hoặc FAIL.");
        }
        if (type == CheckType.EKYC && isPositive(result)) {
            if (request.note() == null || request.note().isBlank()) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "EKYC_REVIEW_NOTE_REQUIRED",
                        "Admin cần ghi kết quả đối chiếu CCCD và ảnh chân dung.");
            }
            List<VerificationDocument> identityDocuments = documentRepository.findByCaregiverId(caregiverId);
            boolean hasFront = identityDocuments.stream()
                    .anyMatch(document -> document.getDocumentType() == DocumentType.IDENTITY_FRONT
                            && document.getStatus() != DocumentStatus.REJECTED
                            && document.getStatus() != DocumentStatus.EXPIRED
                            && document.getFileKey() != null
                            && caregiver.getIdentityNumber() != null
                            && caregiver.getIdentityNumber().equals(document.getDocumentNumber()));
            boolean hasBack = identityDocuments.stream()
                    .anyMatch(document -> document.getDocumentType() == DocumentType.IDENTITY_BACK
                            && document.getStatus() != DocumentStatus.REJECTED
                            && document.getStatus() != DocumentStatus.EXPIRED
                            && document.getFileKey() != null
                            && caregiver.getIdentityNumber() != null
                            && caregiver.getIdentityNumber().equals(document.getDocumentNumber()));
            boolean hasSelfie = identityDocuments.stream()
                    .anyMatch(document -> document.getDocumentType() == DocumentType.SELFIE
                            && document.getStatus() != DocumentStatus.REJECTED
                            && document.getStatus() != DocumentStatus.EXPIRED
                            && document.getFileKey() != null);
            if (!hasFront || !hasBack || !hasSelfie) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "EKYC_DOCUMENTS_INCOMPLETE",
                        "Cần CCCD hai mặt cùng số và ảnh chân dung trước khi Admin xác minh.");
            }
        }
        if (type == CheckType.EXPERIENCE
                && isPositive(result)
                && workHistoryRepository.findByCaregiverId(caregiverId).stream()
                        .noneMatch(history -> "VERIFIED".equals(history.getVerified()))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "WORK_HISTORY_NOT_VERIFIED",
                    "Cần xác minh ít nhất một nơi công tác trước khi đánh dấu kinh nghiệm đạt.");
        }
        if (type == CheckType.PRACTICE_LICENSE
                && isPositive(result)
                && documentRepository
                        .findByCaregiverIdAndDocumentType(caregiverId, DocumentType.PRACTICE_LICENSE)
                        .stream()
                        .noneMatch(document -> document.getFileKey() != null
                                && document.getBackFileKey() != null
                                && document.getDocumentNumber() != null
                                && document.getIssuingAuthority() != null
                                && document.getIssuedAt() != null
                                && document.getExpiresAt() != null
                                && !document.getExpiresAt().isBefore(java.time.LocalDate.now())
                                && document.getScopeServiceCodes() != null
                                && !document.getScopeServiceCodes().isBlank())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "PRACTICE_LICENSE_INCOMPLETE",
                    "Cần đủ ảnh hai mặt và thông tin phạm vi trên GPHN trước khi duyệt.");
        }
        if (type == CheckType.PRACTICE_LICENSE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "PRACTICE_LICENSE_EVIDENCE_REQUIRED",
                    "Đối chiếu giấy phép cần nguồn tra cứu và ảnh chụp qua API license-checks.");
        }
        if (type == CheckType.DIPLOMA
                && isPositive(result)
                && documentRepository.findByCaregiverIdAndDocumentType(caregiverId, DocumentType.DIPLOMA).stream()
                        .noneMatch(document -> document.getFileKey() != null
                                && document.getDegreeSchool() != null
                                && document.getDegreeMajor() != null
                                && document.getGraduationYear() != null)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "DIPLOMA_INCOMPLETE",
                    "Cần trường, ngành, năm tốt nghiệp và ảnh văn bằng trước khi duyệt.");
        }
        VerificationCheck check = new VerificationCheck();
        check.setCaregiverId(caregiverId);
        check.setCheckType(type);
        check.setResult(result);
        check.setScore(request.score());
        check.setCheckedBy(adminId);
        check.setCheckedAt(Instant.now());
        check.setNote(
                type == CheckType.CRIMINAL_RECORD || type == CheckType.HEALTH_CERTIFICATE ? null : request.note());
        VerificationCheck saved = checkRepository.save(check);
        if (isPositive(saved.getResult())) verifyDocumentsFor(type, caregiverId, adminId, caregiver);
        audit.record(
                "CAREGIVER_VERIFICATION_CHECK_RECORDED",
                "Caregiver",
                caregiverId,
                request.checkType() + ":" + request.result());
        return new VerificationCheckResponse(
                saved.getId(),
                type.name(),
                saved.getResult(),
                saved.getScore(),
                saved.getCheckedBy(),
                saved.getCheckedAt(),
                saved.getNote());
    }

    @Override
    @Transactional
    public VerificationCheckResponse recordLicenseCheck(
            UUID caregiverId, UUID adminId, String source, String result, MultipartFile evidence) {
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getAccountId().equals(adminId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN", "Không được tự đối chiếu GPHN.");
        }
        String normalizedResult = result == null ? "" : result.strip().toUpperCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("MATCHED", "NOT_FOUND", "MISMATCH", "EXPIRED").contains(normalizedResult)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "LICENSE_LOOKUP_RESULT_INVALID", "Kết quả tra cứu không hợp lệ.");
        }
        if (source == null
                || source.isBlank()
                || source.length() > 500
                || !source.strip().startsWith("https://")) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "LICENSE_LOOKUP_SOURCE_INVALID", "Cần URL HTTPS của nguồn tra cứu.");
        }
        if (evidence == null
                || evidence.isEmpty()
                || evidence.getSize() > 10L * 1024 * 1024
                || !List.of("image/png", "image/jpeg").contains(evidence.getContentType())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "LICENSE_LOOKUP_EVIDENCE_INVALID",
                    "Ảnh tra cứu phải là PNG/JPEG, tối đa 10 MB.");
        }
        List<VerificationDocument> licenses =
                documentRepository.findByCaregiverIdAndDocumentType(caregiverId, DocumentType.PRACTICE_LICENSE);
        if (licenses.isEmpty()) {
            throw new BusinessException(HttpStatus.CONFLICT, "PRACTICE_LICENSE_REQUIRED", "Hồ sơ chưa có GPHN.");
        }
        if ("MATCHED".equals(normalizedResult)
                && licenses.stream()
                        .noneMatch(document -> document.getFileKey() != null
                                && document.getBackFileKey() != null
                                && document.getDocumentNumber() != null
                                && document.getIssuingAuthority() != null
                                && document.getIssuedAt() != null
                                && document.getExpiresAt() != null
                                && !document.getExpiresAt().isBefore(LocalDate.now())
                                && document.getScopeServiceCodes() != null
                                && !document.getScopeServiceCodes().isBlank())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "PRACTICE_LICENSE_INCOMPLETE",
                    "Thông tin GPHN chưa đầy đủ hoặc đã hết hạn.");
        }
        String key = "caregivers/" + caregiverId + "/license-lookups/" + UuidV7.next(Instant.now())
                + ("image/png".equals(evidence.getContentType()) ? ".png" : ".jpg");
        try {
            fileStorage.put(privateBucket, key, evidence.getBytes(), evidence.getContentType());
        } catch (IOException ex) {
            throw new BusinessException(
                    HttpStatus.BAD_GATEWAY, "LICENSE_LOOKUP_STORAGE_FAILED", "Chưa lưu được ảnh tra cứu.");
        }
        VerificationCheck check = new VerificationCheck();
        check.setCaregiverId(caregiverId);
        check.setCheckType(CheckType.PRACTICE_LICENSE);
        check.setResult(normalizedResult);
        check.setCheckedBy(adminId);
        check.setCheckedAt(Instant.now());
        check.setLookupSource(source.strip());
        check.setLookupEvidenceKey(key);
        VerificationCheck saved = checkRepository.save(check);
        if ("MATCHED".equals(normalizedResult)) {
            long independentReviewers = checkRepository.findByCaregiverId(caregiverId).stream()
                    .filter(c -> c.getCheckType() == CheckType.PRACTICE_LICENSE
                            && "MATCHED".equals(c.getResult())
                            && c.getLookupEvidenceKey() != null)
                    .map(VerificationCheck::getCheckedBy)
                    .distinct()
                    .count();
            if (independentReviewers >= 2) {
                verifyDocumentsFor(CheckType.PRACTICE_LICENSE, caregiverId, adminId, caregiver);
            }
            if (caregiver.getLicenseRecheckDueAt() != null) {
                Instant dueAt = caregiver.getLicenseRecheckDueAt();
                long reviewers = checkRepository.findByCaregiverId(caregiverId).stream()
                        .filter(c -> c.getCheckType() == CheckType.PRACTICE_LICENSE
                                && "MATCHED".equals(c.getResult())
                                && c.getLookupEvidenceKey() != null
                                && !c.getCheckedAt().isBefore(dueAt))
                        .map(VerificationCheck::getCheckedBy)
                        .distinct()
                        .count();
                if (reviewers >= 2) {
                    caregiver.setLicenseRecheckDueAt(null);
                    caregiverRepository.save(caregiver);
                }
            }
        } else {
            for (VerificationDocument license : licenses) {
                license.setStatus(DocumentStatus.REJECTED);
                license.setReviewedBy(adminId);
                license.setReviewedAt(Instant.now());
                license.setRejectReason("LICENSE_LOOKUP_" + normalizedResult);
                documentRepository.save(license);
            }
            caregiver.setStatus(CaregiverStatus.NEEDS_MORE_INFORMATION);
            if ("MISMATCH".equals(normalizedResult) || "NOT_FOUND".equals(normalizedResult)) {
                identityRoleClient.blockFraudRegistration(caregiver.getAccountId());
                caregiver.setSuspectedLicenseFraud(true);
            }
            caregiverRepository.save(caregiver);
            publishReviewUpdate(caregiver, "NEEDS_MORE_INFORMATION");
        }
        audit.record("CAREGIVER_LICENSE_LOOKUP_RECORDED", "Caregiver", caregiverId, normalizedResult);
        return licenseCheckResponse(saved);
    }

    private VerificationCheckResponse licenseCheckResponse(VerificationCheck check) {
        return new VerificationCheckResponse(
                check.getId(),
                check.getCheckType().name(),
                check.getResult(),
                check.getScore(),
                check.getCheckedBy(),
                check.getCheckedAt(),
                check.getNote(),
                check.getLookupSource(),
                check.getLookupEvidenceKey() == null
                        ? null
                        : fileStorage.presignedGetUrl(
                                privateBucket, check.getLookupEvidenceKey(), Duration.ofMinutes(10)));
    }

    @Override
    @Transactional
    public VerificationStatusResponse forwardToPartner(UUID caregiverId, UUID adminId) {
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getAccountId().equals(adminId))
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN", "Không được duyệt hồ sơ của chính mình.");
        if (caregiver.getPartnerOrgId() == null)
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "PARTNER_ORG_REQUIRED",
                    "Hồ sơ phải chọn cơ sở đối tác trước khi chuyển duyệt.");
        List<VerificationDocument> docs = documentRepository.findByCaregiverId(caregiverId);
        List<VerificationCheck> checks = checkRepository.findByCaregiverId(caregiverId);
        List<String> missing = checklist(
                caregiver,
                docs.stream()
                        .map(d -> new VerificationDocumentResponse(
                                d.getId(),
                                d.getDocumentType().name(),
                                d.getStatus().name(),
                                null,
                                null,
                                d.getIssuedAt(),
                                d.getExpiresAt(),
                                d.getRejectReason()))
                        .toList(),
                checks.stream()
                        .map(c -> new VerificationCheckResponse(
                                c.getId(),
                                c.getCheckType().name(),
                                c.getResult(),
                                c.getScore(),
                                c.getCheckedBy(),
                                c.getCheckedAt(),
                                c.getNote()))
                        .toList());
        if (!missing.isEmpty())
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "VERIFICATION_CHECKLIST_INCOMPLETE",
                    "Checklist chưa đạt: " + String.join(", ", missing));
        if (caregiver.getStatus() != CaregiverStatus.PENDING_VERIFICATION
                && caregiver.getStatus() != CaregiverStatus.NEEDS_MORE_INFORMATION)
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CAREGIVER_NOT_READY_FOR_PARTNER_REVIEW",
                    "Hồ sơ không ở trạng thái có thể chuyển cơ sở đối tác duyệt.");
        if (caregiver.isSuspectedLicenseFraud()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "LICENSE_FRAUD_REVIEW_REQUIRED",
                    "Hồ sơ nghi giấy phép giả mạo không thể chuyển duyệt.");
        }
        if (caregiver.getCaregiverType() == CaregiverType.NURSE_MEDICAL) {
            List<VerificationCheck> licenseChecks = checks.stream()
                    .filter(c -> c.getCheckType() == CheckType.PRACTICE_LICENSE)
                    .toList();
            boolean latestMatched = licenseChecks.stream()
                    .max(java.util.Comparator.comparing(VerificationCheck::getCheckedAt))
                    .filter(c -> "MATCHED".equals(c.getResult()) && c.getLookupEvidenceKey() != null)
                    .isPresent();
            long distinctReviewers = licenseChecks.stream()
                    .filter(c -> "MATCHED".equals(c.getResult()) && c.getLookupEvidenceKey() != null)
                    .map(VerificationCheck::getCheckedBy)
                    .distinct()
                    .count();
            if (!latestMatched || distinctReviewers < 2)
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "FOUR_EYES_REQUIRED",
                        "Đối chiếu giấy phép y tế cần hai người kiểm tra khác nhau.");
        }
        caregiver.setStatus(CaregiverStatus.AWAITING_PARTNER_APPROVAL);
        caregiverRepository.save(caregiver);
        StaffAffiliation application = new StaffAffiliation();
        application.setCaregiverId(caregiverId);
        application.setPartnerOrgId(caregiver.getPartnerOrgId());
        application.setStatus("PENDING");
        affiliationRepository.save(application);
        audit.record("CAREGIVER_FORWARDED_TO_PARTNER", "Caregiver", caregiverId, "Preliminary checklist passed");
        publishReviewUpdate(caregiver, "AWAITING_PARTNER_APPROVAL");
        return new VerificationStatusResponse(
                caregiverId,
                caregiver.getStatus().name(),
                List.of(),
                docs.stream()
                        .map(d -> new VerificationDocumentResponse(
                                d.getId(),
                                d.getDocumentType().name(),
                                d.getStatus().name(),
                                null,
                                maskDocumentNumber(d.getDocumentNumber()),
                                d.getIssuedAt(),
                                d.getExpiresAt(),
                                d.getRejectReason()))
                        .toList(),
                true);
    }

    @Override
    @Transactional
    public VerificationStatusResponse reject(UUID caregiverId, UUID adminId, RejectVerificationRequest request) {
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getStatus() == CaregiverStatus.SUSPENDED || caregiver.getStatus() == CaregiverStatus.REVOKED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CAREGIVER_SUSPENSION_ACTIVE",
                    "Quyết định tạm ngưng hoặc thu hồi chỉ được thay đổi qua quy trình kháng nghị.");
        }
        if (caregiver.getAccountId().equals(adminId))
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN", "Không được duyệt hồ sơ của chính mình.");
        caregiver.setStatus(CaregiverStatus.NEEDS_MORE_INFORMATION);
        caregiverRepository.save(caregiver);
        List<VerificationCheck> previousChecks = checkRepository.findByCaregiverId(caregiverId);
        boolean sensitiveDocumentFailed = java.util.stream.Stream.of(
                        CheckType.CRIMINAL_RECORD, CheckType.HEALTH_CERTIFICATE)
                .anyMatch(type -> previousChecks.stream()
                        .filter(check -> check.getCheckType() == type)
                        .max(java.util.Comparator.comparing(
                                VerificationCheck::getCheckedAt,
                                java.util.Comparator.nullsFirst(java.util.Comparator.naturalOrder())))
                        .map(check -> "FAIL".equals(check.getResult()))
                        .orElse(false));
        String safeReason = sensitiveDocumentFailed ? "VERIFICATION_DOCUMENT_NOT_CLEAR" : request.reason();
        Map<String, String> reasons = request.itemReasons() == null ? Map.of() : request.itemReasons();
        if (reasons.isEmpty()
                || reasons.entrySet().stream()
                        .anyMatch(entry -> entry.getValue() == null
                                || entry.getValue().isBlank()
                                || java.util.Arrays.stream(DocumentType.values())
                                        .noneMatch(type -> type.name().equals(entry.getKey())))) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "VERIFICATION_ITEM_REASON_REQUIRED",
                    "Cần ghi lý do cho từng giấy tờ cần bổ sung.");
        }
        for (VerificationDocument document : documentRepository.findByCaregiverId(caregiverId)) {
            String reason = reasons.get(document.getDocumentType().name());
            if (reason != null && !reason.isBlank()) {
                document.setStatus(DocumentStatus.REJECTED);
                document.setReviewedBy(adminId);
                document.setReviewedAt(Instant.now());
                document.setRejectReason(
                        document.getDocumentType() == DocumentType.CRIMINAL_RECORD
                                        || document.getDocumentType() == DocumentType.HEALTH_CERTIFICATE
                                ? null
                                : reason.strip());
                documentRepository.save(document);
            }
        }
        audit.record("CAREGIVER_VERIFICATION_RETURNED", "Caregiver", caregiverId, safeReason);
        publishReviewUpdate(caregiver, "NEEDS_MORE_INFORMATION");
        return new VerificationStatusResponse(
                caregiverId, caregiver.getStatus().name(), List.of(safeReason), List.of(), true);
    }

    @Override
    @Transactional
    public void suspend(
            UUID caregiverId, UUID adminId, String reason, boolean permanent, Instant until, boolean paymentDispute) {
        String reasonCode = reason.contains(":") ? reason.substring(0, reason.indexOf(':')) : reason;
        if (!java.util.Set.of(
                        "SERIOUS_INCIDENT", "FRAUD", "OFF_PLATFORM_PAYMENT", "REPEATED_COMPLAINTS", "FORGED_DOCUMENT")
                .contains(reasonCode)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "SUSPENSION_REASON_INVALID", "Nhóm lý do không hợp lệ.");
        }
        if ((permanent && until != null) || (!permanent && (until == null || !until.isAfter(Instant.now())))) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "SUSPENSION_DURATION_INVALID",
                    "Tạm ngưng cần thời hạn trong tương lai; thu hồi vĩnh viễn không có thời hạn.");
        }
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getStatus() == CaregiverStatus.REVOKED) {
            throw new BusinessException(HttpStatus.CONFLICT, "CAREGIVER_REVOKED", "Hồ sơ đã bị thu hồi vĩnh viễn.");
        }
        if (caregiver.getStatus() == CaregiverStatus.ACTIVE) {
            identityRoleClient.revokeRole(caregiver.getAccountId(), "CAREGIVER", "CAREGIVER_SUSPENDED:" + reason);
        }
        affiliationRepository
                .findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "ACTIVE")
                .ifPresent(affiliation -> {
                    affiliation.setStatus("ENDED");
                    affiliation.setEndedAt(Instant.now());
                    affiliation.setEndReason("CAREGIVER_SUSPENDED");
                    affiliationRepository.save(affiliation);
                });
        affiliationRepository
                .findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "PENDING")
                .ifPresent(affiliation -> {
                    affiliation.setStatus("ENDED");
                    affiliation.setEndedAt(Instant.now());
                    affiliation.setEndReason("CAREGIVER_SUSPENDED");
                    affiliationRepository.save(affiliation);
                });
        if (permanent) caregiver.setStatus(CaregiverStatus.REVOKED);
        else caregiver.setStatus(CaregiverStatus.SUSPENDED);
        caregiverRepository.save(caregiver);
        String reasonText = reason.contains(":") ? reason.substring(reason.indexOf(':') + 1) : reason;
        var suspension = new vn.homecare.caregiver.entity.CaregiverSuspension();
        suspension.setCaregiverId(caregiverId);
        suspension.setReasonCode(reasonCode);
        suspension.setReason(reasonText);
        suspension.setPermanent(permanent);
        suspension.setSuspendedUntil(until);
        suspension.setDecidedBy(adminId);
        suspension.setSuspendedAt(Instant.now());
        suspensionRepository.save(suspension);
        outbox.record(
                "Caregiver",
                caregiverId,
                "caregiver.suspended",
                Map.of(
                        "caregiverId",
                        caregiverId,
                        "reasonCode",
                        reasonCode,
                        "permanent",
                        permanent,
                        "suspendedUntil",
                        until == null ? "" : until.toString(),
                        "decidedBy",
                        adminId,
                        "paymentDispute",
                        paymentDispute));
        audit.record("CAREGIVER_SUSPENDED", "Caregiver", caregiverId, reason);
    }

    @Override
    @Transactional
    public void queuePartnerReapproval(UUID caregiverId) {
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getStatus() != CaregiverStatus.SUSPENDED && caregiver.getStatus() != CaregiverStatus.REVOKED) {
            return;
        }
        if (caregiver.getPartnerOrgId() == null) {
            caregiver.setStatus(CaregiverStatus.NEEDS_MORE_INFORMATION);
        } else {
            caregiver.setStatus(CaregiverStatus.AWAITING_PARTNER_APPROVAL);
            var pending =
                    affiliationRepository.findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "PENDING");
            if (pending.isEmpty()) {
                StaffAffiliation application = new StaffAffiliation();
                application.setCaregiverId(caregiverId);
                application.setPartnerOrgId(caregiver.getPartnerOrgId());
                affiliationRepository.save(application);
            }
        }
        caregiverRepository.save(caregiver);
        audit.record("CAREGIVER_REAPPROVAL_REQUESTED", "Caregiver", caregiverId, "Partner approval required");
    }

    @Override
    @Transactional
    public void reviewExpiredSuspensions() {
        Instant now = Instant.now();
        for (var suspension : suspensionRepository.findByPermanentFalseAndSuspendedUntilLessThanEqual(now)) {
            var latest = suspensionRepository.findFirstByCaregiverIdOrderBySuspendedAtDesc(suspension.getCaregiverId());
            if (latest.isPresent() && latest.get().getId().equals(suspension.getId())) {
                queuePartnerReapproval(suspension.getCaregiverId());
            }
        }
    }

    private List<String> checklist(
            Caregiver caregiver, List<VerificationDocumentResponse> docs, List<VerificationCheckResponse> checks) {
        java.util.LinkedHashSet<String> missing = new java.util.LinkedHashSet<>();
        for (String required :
                List.of("IDENTITY_FRONT", "IDENTITY_BACK", "SELFIE", "CRIMINAL_RECORD", "HEALTH_CERTIFICATE")) {
            if (docs.stream().noneMatch(d -> d.docType().equals(required) && "VERIFIED".equals(d.status())))
                missing.add(required);
        }
        if (caregiver.getCaregiverType() == CaregiverType.NURSE_MEDICAL) {
            for (String required : List.of("PRACTICE_LICENSE", "DIPLOMA")) {
                if (docs.stream().noneMatch(d -> d.docType().equals(required) && "VERIFIED".equals(d.status())))
                    missing.add(required);
            }
        }
        if (caregiver.getLicenseRecheckDueAt() != null) missing.add("LICENSE_RECHECK_DUE");
        for (CheckType required : List.of(
                CheckType.EKYC,
                CheckType.EXPERIENCE,
                CheckType.CRIMINAL_RECORD,
                CheckType.HEALTH_CERTIFICATE,
                CheckType.SKILL_TEST,
                CheckType.TRAINING,
                CheckType.INTERVIEW,
                CheckType.BANK_ACCOUNT)) {
            if (checks.stream()
                    .filter(c -> c.checkType().equals(required.name()))
                    .max(java.util.Comparator.comparing(
                            VerificationCheckResponse::checkedAt,
                            java.util.Comparator.nullsFirst(java.util.Comparator.naturalOrder())))
                    .filter(c -> isPositive(c.result()))
                    .isEmpty()) missing.add(required.name());
        }
        if (workHistoryRepository.findByCaregiverId(caregiver.getId()).stream()
                .noneMatch(history -> "VERIFIED".equals(history.getVerified()))) {
            missing.add(CheckType.EXPERIENCE.name());
        }
        if (!hasCompletedActiveTraining(caregiver.getId())) missing.add(CheckType.TRAINING.name());
        return List.copyOf(missing);
    }

    boolean hasCompletedActiveTraining(UUID caregiverId) {
        var activeCourses = trainingCourseRepository.findByActiveTrueOrderByCourseCodeAscCourseVersionDesc();
        return !activeCourses.isEmpty()
                && activeCourses.stream()
                        .allMatch(course -> trainingProgressRepository
                                .findByCaregiverIdAndCourseCodeAndCourseVersion(
                                        caregiverId, course.getCourseCode(), course.getCourseVersion())
                                .filter(progress -> progress.getCompletedAt() != null)
                                .isPresent());
    }

    private void verifyDocumentsFor(CheckType type, UUID caregiverId, UUID adminId, Caregiver caregiver) {
        DocumentType documentType = switch (type) {
            case EKYC -> null;
            case PRACTICE_LICENSE -> DocumentType.PRACTICE_LICENSE;
            case DIPLOMA -> DocumentType.DIPLOMA;
            case CRIMINAL_RECORD -> DocumentType.CRIMINAL_RECORD;
            case HEALTH_CERTIFICATE -> DocumentType.HEALTH_CERTIFICATE;
            default -> null;
        };
        if (type == CheckType.EKYC) {
            for (VerificationDocument document : documentRepository.findByCaregiverId(caregiverId)) {
                boolean identitySide = (document.getDocumentType() == DocumentType.IDENTITY_FRONT
                                || document.getDocumentType() == DocumentType.IDENTITY_BACK)
                        && caregiver.getIdentityNumber().equals(document.getDocumentNumber());
                if ((identitySide || document.getDocumentType() == DocumentType.SELFIE)
                        && document.getStatus() != DocumentStatus.REJECTED
                        && document.getStatus() != DocumentStatus.EXPIRED) {
                    document.setStatus(DocumentStatus.VERIFIED);
                    document.setReviewedBy(adminId);
                    document.setReviewedAt(Instant.now());
                    document.setRejectReason(null);
                    documentRepository.save(document);
                }
            }
            return;
        }
        if (documentType == null) return;
        for (VerificationDocument document :
                documentRepository.findByCaregiverIdAndDocumentType(caregiverId, documentType)) {
            document.setStatus(DocumentStatus.VERIFIED);
            document.setReviewedBy(adminId);
            document.setReviewedAt(Instant.now());
            document.setRejectReason(null);
            documentRepository.save(document);
        }
    }

    private Caregiver requireCaregiver(UUID id) {
        return caregiverRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CAREGIVER_NOT_FOUND", "Không tìm thấy hồ sơ nhân viên."));
    }

    private void publishReviewUpdate(Caregiver caregiver, String status) {
        outbox.record(
                "Caregiver",
                caregiver.getId(),
                "caregiver.verification-updated",
                Map.of(
                        "caregiverId", caregiver.getId(),
                        "caregiverAccountId", caregiver.getAccountId(),
                        "status", status));
    }

    private static CheckType parseCheckType(String value) {
        try {
            return CheckType.valueOf(value.toUpperCase(java.util.Locale.ROOT));
        } catch (RuntimeException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CHECK_TYPE_INVALID", "Loại kiểm tra không hợp lệ.");
        }
    }

    private static boolean isPositive(String result) {
        return List.of("PASS", "MATCHED", "CLEAR", "VERIFIED", "APPROVED").contains(result);
    }

    private static String maskName(String value) {
        return value == null ? "" : value.replaceAll("(\\s+\\S)$", " $1.");
    }

    static long waitingBusinessDays(Instant submittedAt, Instant now) {
        ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
        LocalDate submitted = submittedAt.atZone(zone).toLocalDate();
        LocalDate today = now.atZone(zone).toLocalDate();
        if (!today.isAfter(submitted)) return 0;
        return submitted
                .plusDays(1)
                .datesUntil(today.plusDays(1))
                .filter(day -> day.getDayOfWeek().getValue() <= 5)
                .count();
    }

    private static String maskDocumentNumber(String value) {
        return value == null || value.length() < 4 ? null : "••••" + value.substring(value.length() - 4);
    }
}
