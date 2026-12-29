package vn.homecare.caregiver.service.impl;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.caregiver.client.BookingProfileAccessClient;
import vn.homecare.caregiver.client.EkycProvider;
import vn.homecare.caregiver.dto.request.EkycRequest;
import vn.homecare.caregiver.dto.request.UpdateCaregiverProfileRequest;
import vn.homecare.caregiver.dto.response.CaregiverProfileResponse;
import vn.homecare.caregiver.dto.response.CaregiverPublicProfileResponse;
import vn.homecare.caregiver.dto.response.EkycResultResponse;
import vn.homecare.caregiver.dto.response.ReputationResponse;
import vn.homecare.caregiver.dto.response.VerificationDocumentResponse;
import vn.homecare.caregiver.dto.response.VerificationStatusResponse;
import vn.homecare.caregiver.dto.response.WorkHistoryResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverSkill;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.CheckType;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.SkillSource;
import vn.homecare.caregiver.entity.VerificationCheck;
import vn.homecare.caregiver.entity.VerificationDocument;
import vn.homecare.caregiver.entity.WorkHistory;
import vn.homecare.caregiver.mapper.CaregiverMapper;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.TestAttemptRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.repository.WorkHistoryRepository;
import vn.homecare.caregiver.security.IdentityImageCipher;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.common.security.LookupHasher;
import vn.homecare.common.storage.FileStorageService;

@Service
public class CaregiverProfileServiceImpl implements vn.homecare.caregiver.service.CaregiverProfileService {
    private final CaregiverRepository caregiverRepository;
    private final PartnerOrganizationRepository partnerOrganizationRepository;
    private final CaregiverSkillRepository skillRepository;
    private final VerificationDocumentRepository documentRepository;
    private final VerificationCheckRepository checkRepository;
    private final WorkHistoryRepository workHistoryRepository;
    private final TestAttemptRepository testAttemptRepository;
    private final CaregiverMapper caregiverMapper;
    private final BookingProfileAccessClient bookingProfileAccessClient;
    private final EkycProvider ekycProvider;
    private final LookupHasher lookupHasher;
    private final FileStorageService fileStorage;
    private final IdentityImageCipher identityImageCipher;
    private final String privateBucket;

    public CaregiverProfileServiceImpl(
            CaregiverRepository caregiverRepository,
            PartnerOrganizationRepository partnerOrganizationRepository,
            CaregiverSkillRepository skillRepository,
            VerificationDocumentRepository documentRepository,
            VerificationCheckRepository checkRepository,
            WorkHistoryRepository workHistoryRepository,
            TestAttemptRepository testAttemptRepository,
            CaregiverMapper caregiverMapper,
            BookingProfileAccessClient bookingProfileAccessClient,
            EkycProvider ekycProvider,
            LookupHasher lookupHasher,
            FileStorageService fileStorage,
            IdentityImageCipher identityImageCipher,
            @Value("${homecare.storage.bucket:homecare-private}") String privateBucket) {
        this.caregiverRepository = caregiverRepository;
        this.partnerOrganizationRepository = partnerOrganizationRepository;
        this.skillRepository = skillRepository;
        this.documentRepository = documentRepository;
        this.checkRepository = checkRepository;
        this.workHistoryRepository = workHistoryRepository;
        this.testAttemptRepository = testAttemptRepository;
        this.caregiverMapper = caregiverMapper;
        this.bookingProfileAccessClient = bookingProfileAccessClient;
        this.ekycProvider = ekycProvider;
        this.lookupHasher = lookupHasher;
        this.fileStorage = fileStorage;
        this.identityImageCipher = identityImageCipher;
        this.privateBucket = privateBucket;
    }

    @Override
    @Transactional(readOnly = true)
    public CaregiverProfileResponse getMine(UUID accountId) {
        Caregiver caregiver = requireByAccount(accountId);
        return caregiverMapper.toProfile(
                caregiver,
                skillRepository.findByCaregiverId(caregiver.getId()),
                workHistoryRepository.findByCaregiverId(caregiver.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public UUID idByAccountId(UUID accountId) {
        return requireByAccount(accountId).getId();
    }

    @Override
    @Transactional
    public CaregiverProfileResponse updateMine(
            UUID accountId, UUID partnerOrgId, UpdateCaregiverProfileRequest request) {
        if (request.dateOfBirth().isAfter(LocalDate.now().minusYears(18))) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "CAREGIVER_AGE_RESTRICTED", "Nhân viên phải từ đủ 18 tuổi.");
        }
        Caregiver caregiver = caregiverRepository.findByAccountId(accountId).orElseGet(() -> {
            Caregiver created = new Caregiver();
            created.setAccountId(accountId);
            created.setStatus(CaregiverStatus.DRAFT);
            return created;
        });
        caregiver.updateProfile(
                request.fullName().strip(),
                request.dateOfBirth(),
                request.gender(),
                request.title(),
                caregiver.getPortraitKey());
        if (request.languages() != null)
            caregiver.setLanguages(request.languages().stream()
                    .filter(v -> v != null && !v.isBlank())
                    .map(String::strip)
                    .map(v -> v.toUpperCase(Locale.ROOT))
                    .distinct()
                    .toArray(String[]::new));
        if (caregiver.getPartnerOrgId() == null && partnerOrgId != null) {
            var partner = partnerOrganizationRepository
                    .findById(partnerOrgId)
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.BAD_REQUEST, "PARTNER_ORG_NOT_FOUND", "Cơ sở đối tác không tồn tại."));
            if (partner.getStatus() != vn.homecare.caregiver.entity.PartnerOrgStatus.ACTIVE)
                throw new BusinessException(
                        HttpStatus.CONFLICT, "PARTNER_ORG_INACTIVE", "Chỉ có thể chọn cơ sở đối tác đang hoạt động.");
            caregiver.setPartnerOrgId(partnerOrgId);
        }
        try {
            caregiver.setCaregiverType(
                    CaregiverType.valueOf(request.caregiverType().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "CAREGIVER_TYPE_INVALID", "Loại nhân viên không hợp lệ.");
        }
        Caregiver saved = caregiverRepository.save(caregiver);
        List<CaregiverSkill> existingSkills = skillRepository.findByCaregiverId(saved.getId());
        skillRepository.deleteAll(existingSkills.stream()
                .filter(skill -> skill.getSource() == SkillSource.SELF_REPORTED)
                .toList());
        java.util.Set<String> testedOrVerifiedCodes = existingSkills.stream()
                .filter(skill -> skill.getSource() != SkillSource.SELF_REPORTED)
                .map(CaregiverSkill::getSkillCode)
                .collect(java.util.stream.Collectors.toSet());
        if (request.skills() != null) {
            for (String skill : request.skills().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::strip)
                    .distinct()
                    .toList()) {
                if (testedOrVerifiedCodes.contains(skill)) continue;
                vn.homecare.caregiver.entity.CaregiverSkill item = new vn.homecare.caregiver.entity.CaregiverSkill();
                item.setId(UuidV7.next(java.time.Instant.now()));
                item.setCaregiverId(saved.getId());
                item.setSkillCode(skill);
                item.setSource(SkillSource.SELF_REPORTED);
                skillRepository.save(item);
            }
        }
        if (request.workHistory() != null) {
            List<WorkHistory> existingHistory = workHistoryRepository.findByCaregiverId(saved.getId());
            java.util.Set<UUID> retained = new java.util.HashSet<>();
            for (var item : request.workHistory()) {
                if (item.toDate() != null && item.toDate().isBefore(item.fromDate()))
                    throw new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "WORK_HISTORY_DATE_INVALID",
                            "Ngày kết thúc phải sau ngày bắt đầu.");
                WorkHistory history = existingHistory.stream()
                        .filter(previous -> item.id() != null
                                ? previous.getId().equals(item.id())
                                : previous.getOrganization()
                                                .equals(item.organization().strip())
                                        && previous.getFromDate().equals(item.fromDate()))
                        .findFirst()
                        .orElseGet(WorkHistory::new);
                if (!"SELF_REPORTED".equals(history.getVerified())) {
                    continue;
                }
                history.setCaregiverId(saved.getId());
                history.setOrganization(item.organization().strip());
                history.setDepartment(item.department());
                history.setPosition(item.position());
                history.setFromDate(item.fromDate());
                history.setToDate(item.toDate());
                history.setVerified("SELF_REPORTED");
                history.setReferenceOneName(blankToNull(item.referenceOneName()));
                history.setReferenceOnePhone(blankToNull(item.referenceOnePhone()));
                history.setReferenceOneTitle(blankToNull(item.referenceOneTitle()));
                history.setReferenceOneRelation(blankToNull(item.referenceOneRelation()));
                history.setReferenceTwoName(blankToNull(item.referenceTwoName()));
                history.setReferenceTwoPhone(blankToNull(item.referenceTwoPhone()));
                history.setReferenceTwoTitle(blankToNull(item.referenceTwoTitle()));
                history.setReferenceTwoRelation(blankToNull(item.referenceTwoRelation()));
                if (history.getId() != null) retained.add(history.getId());
                workHistoryRepository.save(history);
            }
            workHistoryRepository.deleteAll(existingHistory.stream()
                    .filter(history -> "SELF_REPORTED".equals(history.getVerified()))
                    .filter(history -> !retained.contains(history.getId()))
                    .toList());
        }
        return caregiverMapper.toProfile(
                saved,
                skillRepository.findByCaregiverId(saved.getId()),
                workHistoryRepository.findByCaregiverId(saved.getId()));
    }

    @Override
    @Transactional
    public WorkHistoryResponse uploadWorkHistoryEvidence(
            UUID accountId, UUID workHistoryId, String evidenceType, MultipartFile file) {
        Caregiver caregiver = requireByAccount(accountId);
        WorkHistory history = workHistoryRepository
                .findById(workHistoryId)
                .filter(item -> item.getCaregiverId().equals(caregiver.getId()))
                .orElseThrow(() -> notFound("WORK_HISTORY_NOT_FOUND"));
        if ("VERIFIED".equals(history.getVerified())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "VERIFIED_HISTORY_LOCKED", "Kinh nghiệm đã xác minh không thể tự sửa.");
        }
        if (!List.of("EMPLOYMENT_CERTIFICATE", "LABOR_CONTRACT", "SOCIAL_INSURANCE_BOOK")
                .contains(evidenceType)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "WORK_EVIDENCE_TYPE_INVALID", "Loại giấy tờ công tác không hợp lệ.");
        }
        if (file == null || file.isEmpty() || file.getSize() > 10L * 1024 * 1024) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "DOCUMENT_FILE_INVALID", "Tệp phải có nội dung và không quá 10 MB.");
        }
        String contentType = file.getContentType();
        if (!List.of("application/pdf", "image/jpeg", "image/png").contains(contentType)) {
            throw new BusinessException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "DOCUMENT_FILE_TYPE_INVALID",
                    "Chỉ nhận tệp PDF, JPEG hoặc PNG.");
        }
        String extension = switch (contentType) {
            case "application/pdf" -> ".pdf";
            case "image/png" -> ".png";
            default -> ".jpg";
        };
        String fileKey = "caregivers/" + caregiver.getId() + "/work-histories/" + workHistoryId + "/"
                + UuidV7.next(java.time.Instant.now()) + extension;
        try {
            fileStorage.put(privateBucket, fileKey, file.getBytes(), contentType);
        } catch (IOException ex) {
            throw new BusinessException(
                    HttpStatus.BAD_GATEWAY, "DOCUMENT_STORAGE_FAILED", "Chưa lưu được giấy tờ. Vui lòng thử lại.");
        }
        history.setDocumentKey(fileKey);
        history.setEvidenceType(evidenceType);
        history.setVerified("SELF_REPORTED");
        history.setReferenceReview(null);
        history.setReviewedBy(null);
        history.setReviewedAt(null);
        return caregiverMapper.toWorkHistoryResponse(workHistoryRepository.save(history));
    }

    @Override
    @Transactional
    public VerificationDocumentResponse uploadDocument(
            UUID accountId,
            String docType,
            String documentNumber,
            LocalDate issuedAt,
            LocalDate expiresAt,
            MultipartFile file) {
        return uploadDocument(accountId, docType, documentNumber, issuedAt, expiresAt, file, null);
    }

    @Override
    @Transactional
    public VerificationDocumentResponse uploadDocument(
            UUID accountId,
            String docType,
            String documentNumber,
            LocalDate issuedAt,
            LocalDate expiresAt,
            MultipartFile file,
            vn.homecare.caregiver.dto.request.ProfessionalDocumentDetails details) {
        Caregiver caregiver = requireByAccount(accountId);
        DocumentType type = parseDocumentType(docType);
        if (file == null || file.isEmpty() || file.getSize() > 10L * 1024 * 1024) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "DOCUMENT_FILE_INVALID", "Tệp phải có nội dung và không quá 10 MB.");
        }
        String contentType = file.getContentType();
        if (!List.of("application/pdf", "image/jpeg", "image/png").contains(contentType)) {
            throw new BusinessException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "DOCUMENT_FILE_TYPE_INVALID",
                    "Chỉ nhận tệp PDF, JPEG hoặc PNG.");
        }
        if ((type == DocumentType.IDENTITY_FRONT || type == DocumentType.IDENTITY_BACK)
                && (!List.of("image/jpeg", "image/png").contains(contentType)
                        || documentNumber == null
                        || !documentNumber.matches("[0-9]{12}"))) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "IDENTITY_DOCUMENT_INVALID",
                    "Cần ảnh JPEG/PNG và số CCCD 12 chữ số cho mỗi mặt giấy tờ.");
        }
        if (type == DocumentType.SELFIE) {
            if (!List.of("image/jpeg", "image/png").contains(contentType)) {
                throw new BusinessException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "PORTRAIT_IMAGE_REQUIRED",
                        "Ảnh chân dung phải là JPEG hoặc PNG.");
            }
            try {
                var image = javax.imageio.ImageIO.read(file.getInputStream());
                if (image == null || image.getWidth() < 320 || image.getHeight() < 320) {
                    throw new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "PORTRAIT_IMAGE_TOO_SMALL",
                            "Ảnh chân dung cần rõ mặt và kích thước tối thiểu 320 × 320 px.");
                }
            } catch (IOException ex) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST, "PORTRAIT_IMAGE_INVALID", "Không đọc được ảnh chân dung.");
            }
        }
        LocalDate today = LocalDate.now();
        if (type == DocumentType.CRIMINAL_RECORD || type == DocumentType.HEALTH_CERTIFICATE) {
            if (issuedAt == null || issuedAt.isAfter(today) || issuedAt.isBefore(today.minusMonths(6))) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "DOCUMENT_ISSUED_DATE_INVALID",
                        "Lý lịch tư pháp và giấy khám sức khỏe phải được cấp trong 6 tháng gần đây.");
            }
            LocalDate renewalDue = issuedAt.plusMonths(12);
            if (expiresAt == null || expiresAt.isAfter(renewalDue)) expiresAt = renewalDue;
        }
        if (expiresAt != null && expiresAt.isBefore(today)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DOCUMENT_EXPIRED", "Giấy tờ đã hết hạn.");
        }
        if (type == DocumentType.PRACTICE_LICENSE && caregiver.getCaregiverType() != CaregiverType.NURSE_MEDICAL) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "PRACTICE_LICENSE_NOT_APPLICABLE",
                    "Chỉ hồ sơ nhân viên y tế nộp giấy phép hành nghề.");
        }
        if (type == DocumentType.PRACTICE_LICENSE) {
            if (details == null
                    || documentNumber == null
                    || documentNumber.isBlank()
                    || details.issuingAuthority() == null
                    || details.issuingAuthority().isBlank()
                    || issuedAt == null
                    || issuedAt.isAfter(today)
                    || expiresAt == null
                    || details.scopeServiceCodes() == null
                    || details.scopeServiceCodes().isEmpty()
                    || details.scopeServiceCodes().stream()
                            .anyMatch(code -> code == null || !code.matches("[A-Za-z0-9_-]{2,60}"))
                    || details.backFile() == null
                    || details.backFile().isEmpty()
                    || details.backFile().getSize() > 10L * 1024 * 1024
                    || !List.of("image/jpeg", "image/png")
                            .contains(details.backFile().getContentType())
                    || !List.of("image/jpeg", "image/png").contains(contentType)) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "PRACTICE_LICENSE_INCOMPLETE",
                        "Cần đủ số, cơ quan cấp, ngày cấp, hạn, phạm vi dịch vụ và ảnh hai mặt GPHN.");
            }
        }
        if (type == DocumentType.DIPLOMA
                && (details == null
                        || details.degreeSchool() == null
                        || details.degreeSchool().isBlank()
                        || details.degreeMajor() == null
                        || details.degreeMajor().isBlank()
                        || details.graduationYear() == null
                        || details.graduationYear() < 1950
                        || details.graduationYear() > today.getYear())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "DIPLOMA_INCOMPLETE", "Cần trường, ngành, năm tốt nghiệp và ảnh văn bằng.");
        }
        String extension = switch (contentType) {
            case "application/pdf" -> ".pdf";
            case "image/png" -> ".png";
            default -> ".jpg";
        };
        String fileKey = "caregivers/" + caregiver.getId() + "/verification/"
                + UuidV7.next(java.time.Instant.now()) + extension
                + (type == DocumentType.IDENTITY_FRONT
                                || type == DocumentType.IDENTITY_BACK
                                || type == DocumentType.SELFIE
                        ? ".enc"
                        : "");
        try {
            byte[] content = file.getBytes();
            fileStorage.put(
                    privateBucket,
                    fileKey,
                    fileKey.endsWith(".enc") ? identityImageCipher.encrypt(content) : content,
                    fileKey.endsWith(".enc") ? "application/octet-stream" : contentType);
            if (type == DocumentType.PRACTICE_LICENSE) {
                MultipartFile back = details.backFile();
                String backExtension = "image/png".equals(back.getContentType()) ? ".png" : ".jpg";
                fileStorage.put(
                        privateBucket, fileKey + "-back" + backExtension, back.getBytes(), back.getContentType());
            }
        } catch (IOException ex) {
            throw new BusinessException(
                    HttpStatus.BAD_GATEWAY, "DOCUMENT_STORAGE_FAILED", "Chưa lưu được giấy tờ. Vui lòng thử lại.");
        }
        VerificationDocument document = new VerificationDocument();
        document.setCaregiverId(caregiver.getId());
        document.setDocumentType(type);
        document.setFileKey(fileKey);
        if (type == DocumentType.PRACTICE_LICENSE) {
            MultipartFile back = details.backFile();
            document.setBackFileKey(fileKey + "-back" + ("image/png".equals(back.getContentType()) ? ".png" : ".jpg"));
            document.setIssuingAuthority(details.issuingAuthority().strip());
            document.setScopeServiceCodes(details.scopeServiceCodes().stream()
                    .map(code -> code.toUpperCase(Locale.ROOT))
                    .distinct()
                    .collect(java.util.stream.Collectors.joining(",")));
        }
        if (type == DocumentType.DIPLOMA) {
            document.setDegreeSchool(details.degreeSchool().strip());
            document.setDegreeMajor(details.degreeMajor().strip());
            document.setGraduationYear(details.graduationYear());
        }
        document.setDocumentNumber(documentNumber);
        document.setIssuedAt(issuedAt);
        document.setExpiresAt(expiresAt);
        document.setStatus(DocumentStatus.PENDING);
        VerificationDocument saved = documentRepository.save(document);
        if (type == DocumentType.SELFIE) {
            caregiver.setPortraitKey(fileKey);
            caregiverRepository.save(caregiver);
        }
        return toDocumentResponse(saved);
    }

    @Override
    @Transactional
    public EkycResultResponse runEkyc(UUID accountId, EkycRequest request) {
        Caregiver caregiver = requireByAccount(accountId);
        if (caregiver.getStatus() == CaregiverStatus.REVOKED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CAREGIVER_REVOKED",
                    "Hồ sơ đã bị thu hồi; chỉ quyết định kháng nghị mới có thể mở lại hồ sơ.");
        }
        if (caregiver.isSuspectedLicenseFraud()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "LICENSE_FRAUD_REVIEW_REQUIRED",
                    "Hồ sơ đang chờ Admin xử lý nghi vấn giấy phép; không thể đổi CCCD.");
        }
        String identityHash = lookupHasher.hash(request.identityNumber());
        if (caregiverRepository.existsByIdentityNumberHash(identityHash)
                && !identityHash.equals(caregiver.getIdentityNumberHash())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "IDENTITY_ALREADY_LINKED", "CCCD đã liên kết với tài khoản khác.");
        }
        VerificationDocument front =
                requireOwnedDocument(caregiver.getId(), request.frontDocumentId(), DocumentType.IDENTITY_FRONT);
        VerificationDocument back =
                requireOwnedDocument(caregiver.getId(), request.backDocumentId(), DocumentType.IDENTITY_BACK);
        VerificationDocument selfie =
                requireOwnedDocument(caregiver.getId(), request.selfieDocumentId(), DocumentType.SELFIE);
        if (!request.identityNumber().matches("[0-9]{12}")) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "IDENTITY_NUMBER_INVALID", "Số CCCD phải có 12 chữ số.");
        }
        if (!request.identityNumber().equals(front.getDocumentNumber())
                || !request.identityNumber().equals(back.getDocumentNumber())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "EKYC_DOCUMENT_NUMBER_MISMATCH",
                    "Số CCCD trên hai mặt giấy tờ phải khớp với số đã nhập.");
        }
        caregiver.setIdentityNumber(request.identityNumber());
        caregiver.setIdentityNumberHash(identityHash);
        EkycResultResponse result = ekycProvider.verify(request, caregiver.getFullName(), caregiver.getDateOfBirth());
        if ("MATCHED".equalsIgnoreCase(result.result())) {
            for (VerificationDocument document : List.of(front, back, selfie)) {
                document.setStatus(DocumentStatus.VERIFIED);
                document.setReviewedAt(java.time.Instant.now());
                documentRepository.save(document);
            }
        }
        caregiver.setStatus(
                "DETAILS_MISMATCH".equals(result.result())
                        ? CaregiverStatus.NEEDS_MORE_INFORMATION
                        : CaregiverStatus.PENDING_VERIFICATION);
        caregiverRepository.save(caregiver);
        VerificationCheck check = new VerificationCheck();
        check.setCaregiverId(caregiver.getId());
        check.setCheckType(CheckType.EKYC);
        check.setResult(result.result());
        check.setScore(result.score());
        check.setCheckedBy(accountId);
        check.setCheckedAt(java.time.Instant.now());
        check.setNote("eKYC provider result");
        checkRepository.save(check);
        return new EkycResultResponse(
                caregiver.getId(), result.result(), result.score(), result.manualReviewRequired(), result.nextStep());
    }

    @Override
    @Transactional(readOnly = true)
    public VerificationStatusResponse getVerificationStatus(UUID accountId) {
        Caregiver caregiver = requireByAccount(accountId);
        List<VerificationDocument> docs = documentRepository.findByCaregiverId(caregiver.getId());
        List<String> required = new ArrayList<>(
                List.of("IDENTITY_FRONT", "IDENTITY_BACK", "SELFIE", "CRIMINAL_RECORD", "HEALTH_CERTIFICATE"));
        if (caregiver.getCaregiverType() == CaregiverType.NURSE_MEDICAL) {
            required.add("PRACTICE_LICENSE");
            required.add("DIPLOMA");
        }
        List<String> missing = new ArrayList<>(required.stream()
                .filter(type -> docs.stream()
                        .noneMatch(d ->
                                d.getDocumentType().name().equals(type) && d.getStatus() == DocumentStatus.VERIFIED))
                .toList());
        List<VerificationCheck> checks = checkRepository.findByCaregiverId(caregiver.getId());
        for (CheckType type : List.of(
                CheckType.EKYC,
                CheckType.EXPERIENCE,
                CheckType.CRIMINAL_RECORD,
                CheckType.HEALTH_CERTIFICATE,
                CheckType.SKILL_TEST,
                CheckType.TRAINING,
                CheckType.INTERVIEW,
                CheckType.BANK_ACCOUNT)) {
            boolean passed = checks.stream()
                    .filter(check -> check.getCheckType() == type)
                    .max(java.util.Comparator.comparing(
                            VerificationCheck::getCheckedAt,
                            java.util.Comparator.nullsFirst(java.util.Comparator.naturalOrder())))
                    .map(check -> List.of("PASS", "MATCHED", "CLEAR", "VERIFIED", "APPROVED")
                            .contains(check.getResult()))
                    .orElse(false);
            if (!passed && !missing.contains(type.name())) missing.add(type.name());
        }
        return new VerificationStatusResponse(
                caregiver.getId(),
                caregiver.getStatus().name(),
                missing,
                docs.stream()
                        .sorted(java.util.Comparator.comparing(
                                VerificationDocument::getCreatedAt,
                                java.util.Comparator.nullsFirst(java.util.Comparator.naturalOrder())))
                        .map(this::toDocumentResponse)
                        .toList(),
                true);
    }

    @Override
    @Transactional(readOnly = true)
    public CaregiverPublicProfileResponse getPublicProfile(UUID accountId, UUID bookingId, UUID caregiverId) {
        final boolean allowed;
        try {
            allowed = bookingProfileAccessClient.canViewCaregiverProfile(bookingId, accountId, caregiverId);
        } catch (RestClientException ex) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "BOOKING_AUTH_UNAVAILABLE",
                    "Không thể xác minh quyền xem hồ sơ lúc này.");
        }
        if (!allowed) {
            throw new BusinessException(
                    HttpStatus.NOT_FOUND, "CAREGIVER_PROFILE_NOT_FOUND", "Không tìm thấy hồ sơ nhân viên.");
        }
        Caregiver caregiver =
                caregiverRepository.findById(caregiverId).orElseThrow(() -> notFound("CAREGIVER_NOT_FOUND"));
        if (caregiver.getStatus() != CaregiverStatus.ACTIVE) throw notFound("CAREGIVER_NOT_FOUND");
        List<String> badges = new ArrayList<>();
        if (checkRepository.findByCaregiverId(caregiverId).stream()
                .anyMatch(c -> c.getCheckType() == CheckType.EKYC && "MATCHED".equals(c.getResult())))
            badges.add("IDENTITY_VERIFIED");
        if (documentRepository.existsByCaregiverIdAndDocumentTypeAndStatus(
                caregiverId, DocumentType.PRACTICE_LICENSE, DocumentStatus.VERIFIED)) badges.add("LICENSE_VERIFIED");
        if (documentRepository.existsByCaregiverIdAndDocumentTypeAndStatus(
                caregiverId, DocumentType.CRIMINAL_RECORD, DocumentStatus.VERIFIED))
            badges.add("CRIMINAL_RECORD_CLEAR");
        long verifiedMonths = verifiedMonths(workHistoryRepository.findByCaregiverId(caregiverId));
        long verifiedYears = verifiedMonths / 12;
        if (verifiedMonths > 0) badges.add("EXPERIENCE_VERIFIED:" + verifiedYears);
        String fullName = caregiver.getFullName();
        String displayName;
        if (fullName == null || fullName.isBlank()) {
            displayName = "Nhân viên";
        } else {
            String trimmed = fullName.trim();
            int lastSpace = trimmed.lastIndexOf(' ');
            String lastName = trimmed.substring(lastSpace + 1);
            displayName = (lastSpace < 0 ? "" : trimmed.substring(0, lastSpace + 1))
                    + lastName.substring(0, lastName.offsetByCodePoints(0, 1)) + ".";
        }
        String licenseLastFour =
                documentRepository.findByCaregiverIdAndDocumentType(caregiverId, DocumentType.PRACTICE_LICENSE).stream()
                        .filter(d -> d.getStatus() == DocumentStatus.VERIFIED)
                        .map(VerificationDocument::getDocumentNumber)
                        .filter(v -> v != null && !v.isBlank())
                        .map(v -> v.substring(Math.max(0, v.length() - 4)))
                        .findFirst()
                        .orElse(null);
        return new CaregiverPublicProfileResponse(
                caregiverId,
                displayName,
                caregiver.getPortraitKey() == null
                        ? null
                        : fileStorage.presignedGetUrl(
                                privateBucket, caregiver.getPortraitKey(), Duration.ofMinutes(10)),
                caregiver.getCaregiverType().name(),
                caregiver.getTitle(),
                caregiver.getLevel().name(),
                caregiver.getRatingAverage(),
                caregiver.getReviewCount(),
                caregiver.getCompletedShiftCount(),
                caregiver.getReputationScore(),
                badges,
                skillRepository.findByCaregiverId(caregiverId).stream()
                        .filter(skill -> skill.getSource() != SkillSource.SELF_REPORTED)
                        .map(CaregiverSkill::getSkillCode)
                        .toList(),
                licenseLastFour,
                verifiedYears);
    }

    @Override
    @Transactional(readOnly = true)
    public ReputationResponse getReputation(UUID accountId) {
        Caregiver caregiver = requireByAccount(accountId);
        long verifiedMonths = verifiedMonths(workHistoryRepository.findByCaregiverId(caregiver.getId()));
        return new ReputationResponse(
                caregiver.getId(),
                caregiver.getReputationScore(),
                caregiver.getLevel().name(),
                caregiver.getRatingAverage(),
                caregiver.getCompletedShiftCount(),
                verifiedMonths,
                caregiver.isProbation());
    }

    private static long verifiedMonths(List<WorkHistory> histories) {
        LocalDate today = LocalDate.now();
        var periods = histories.stream()
                .filter(history -> "VERIFIED".equals(history.getVerified()) && history.getFromDate() != null)
                .map(history -> new LocalDate[] {
                    history.getFromDate(), history.getToDate() == null ? today : history.getToDate()
                })
                .filter(period -> period[1].isAfter(period[0]))
                .sorted(java.util.Comparator.comparing(period -> period[0]))
                .toList();
        long months = 0;
        LocalDate start = null;
        LocalDate end = null;
        for (LocalDate[] period : periods) {
            if (start == null) {
                start = period[0];
                end = period[1];
            } else if (period[0].isAfter(end)) {
                months += ChronoUnit.MONTHS.between(start, end);
                start = period[0];
                end = period[1];
            } else if (period[1].isAfter(end)) {
                end = period[1];
            }
        }
        if (start != null) months += ChronoUnit.MONTHS.between(start, end);
        return months;
    }

    private Caregiver requireByAccount(UUID accountId) {
        return caregiverRepository
                .findByAccountId(accountId)
                .orElseThrow(() -> notFound("CAREGIVER_PROFILE_NOT_FOUND"));
    }

    private VerificationDocument requireOwnedDocument(UUID caregiverId, UUID documentId, DocumentType type) {
        if (documentId == null)
            throw new BusinessException(HttpStatus.BAD_REQUEST, "EKYC_DOCUMENT_REQUIRED", "Thiếu ảnh giấy tờ eKYC.");
        VerificationDocument document =
                documentRepository.findById(documentId).orElseThrow(() -> notFound("DOCUMENT_NOT_FOUND"));
        if (!document.getCaregiverId().equals(caregiverId) || document.getDocumentType() != type) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "EKYC_DOCUMENT_INVALID", "Ảnh giấy tờ eKYC không hợp lệ.");
        }
        if (document.getStatus() == DocumentStatus.REJECTED || document.getStatus() == DocumentStatus.EXPIRED)
            throw new BusinessException(
                    HttpStatus.CONFLICT, "EKYC_DOCUMENT_NOT_USABLE", "Giấy tờ cần được tải lại trước khi xác minh.");
        return document;
    }

    private VerificationDocumentResponse toDocumentResponse(VerificationDocument document) {
        String number = document.getDocumentNumber();
        String masked = number == null || number.length() < 4 ? null : "••••" + number.substring(number.length() - 4);
        return new VerificationDocumentResponse(
                document.getId(),
                document.getDocumentType().name(),
                document.getStatus().name(),
                null,
                masked,
                document.getIssuedAt(),
                document.getExpiresAt(),
                document.getRejectReason());
    }

    private static DocumentType parseDocumentType(String type) {
        try {
            return DocumentType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DOCUMENT_TYPE_INVALID", "Loại giấy tờ không hợp lệ.");
        }
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy hồ sơ nhân viên.");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
