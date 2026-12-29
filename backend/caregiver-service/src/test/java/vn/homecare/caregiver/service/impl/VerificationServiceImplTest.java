package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.dto.request.RecordCheckRequest;
import vn.homecare.caregiver.dto.request.RejectVerificationRequest;
import vn.homecare.caregiver.dto.request.ReviewWorkHistoryRequest;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverSuspension;
import vn.homecare.caregiver.entity.CheckType;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.StaffAffiliation;
import vn.homecare.caregiver.entity.TrainingCourse;
import vn.homecare.caregiver.entity.TrainingProgress;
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
import vn.homecare.caregiver.security.IdentityImageCipher;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.storage.FileStorageService;

class VerificationServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final VerificationCheckRepository checks = mock(VerificationCheckRepository.class);
    private final VerificationDocumentRepository documents = mock(VerificationDocumentRepository.class);
    private final AuditEventRecorder audit = mock(AuditEventRecorder.class);
    private final TrainingCourseRepository courses = mock(TrainingCourseRepository.class);
    private final TrainingProgressRepository progress = mock(TrainingProgressRepository.class);
    private final CaregiverSuspensionRepository suspensions = mock(CaregiverSuspensionRepository.class);
    private final StaffAffiliationRepository affiliations = mock(StaffAffiliationRepository.class);
    private final vn.homecare.caregiver.repository.WorkHistoryRepository workHistories =
            mock(vn.homecare.caregiver.repository.WorkHistoryRepository.class);
    private final IdentityRoleClient identityRoles = mock(IdentityRoleClient.class);
    private final OutboxEventRecorder outbox = mock(OutboxEventRecorder.class);
    private final VerificationServiceImpl service = new VerificationServiceImpl(
            caregivers,
            documents,
            checks,
            mock(CaregiverSkillRepository.class),
            mock(CaregiverMapper.class),
            audit,
            outbox,
            identityRoles,
            suspensions,
            mock(FileStorageService.class),
            mock(IdentityImageCipher.class),
            "private-bucket",
            workHistories,
            affiliations,
            courses,
            progress);

    @Test
    void adminCannotApproveEkycWithoutBothMatchingSidesAndSelfie() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        caregiver.setIdentityNumber("012345678901");
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(documents.findByCaregiverId(caregiverId))
                .thenReturn(List.of(
                        identityDocument(DocumentType.IDENTITY_FRONT, "012345678901"),
                        identityDocument(DocumentType.IDENTITY_BACK, "999999999999"),
                        identityDocument(DocumentType.SELFIE, null)));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.recordCheck(
                        caregiverId, UUID.randomUUID(), new RecordCheckRequest("EKYC", "PASS", null, "Manual review")));

        assertEquals("EKYC_DOCUMENTS_INCOMPLETE", error.getErrorCode());
        verifyNoInteractions(checks);
    }

    @Test
    void adminApprovalMarksAllThreeIdentityDocumentsVerified() {
        UUID caregiverId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        caregiver.setIdentityNumber("012345678901");
        var front = identityDocument(DocumentType.IDENTITY_FRONT, "012345678901");
        var back = identityDocument(DocumentType.IDENTITY_BACK, "012345678901");
        var selfie = identityDocument(DocumentType.SELFIE, null);
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(documents.findByCaregiverId(caregiverId)).thenReturn(List.of(front, back, selfie));
        when(checks.save(any(VerificationCheck.class))).thenAnswer(call -> call.getArgument(0));

        service.recordCheck(caregiverId, adminId, new RecordCheckRequest("EKYC", "PASS", null, "Manual review"));

        for (VerificationDocument document : List.of(front, back, selfie)) {
            assertEquals(DocumentStatus.VERIFIED, document.getStatus());
            assertEquals(adminId, document.getReviewedBy());
            verify(documents).save(document);
        }
    }

    private static VerificationDocument identityDocument(DocumentType type, String number) {
        VerificationDocument document = new VerificationDocument();
        document.setDocumentType(type);
        document.setDocumentNumber(number);
        document.setFileKey("private/identity.png");
        return document;
    }

    @Test
    void licenseLookupStoresPrivateEvidenceAndRejectsMismatch() {
        UUID caregiverId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.PENDING_VERIFICATION);
        VerificationDocument license = new VerificationDocument();
        license.setDocumentType(DocumentType.PRACTICE_LICENSE);
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(documents.findByCaregiverIdAndDocumentType(caregiverId, DocumentType.PRACTICE_LICENSE))
                .thenReturn(List.of(license));
        when(checks.save(any(VerificationCheck.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MockMultipartFile evidence = new MockMultipartFile("evidence", "lookup.png", "image/png", new byte[] {1, 2});

        var response = service.recordLicenseCheck(
                caregiverId, adminId, "https://so-y-te.example/lookup", "MISMATCH", evidence);

        assertEquals("MISMATCH", response.result());
        assertEquals("https://so-y-te.example/lookup", response.lookupSource());
        assertEquals(DocumentStatus.REJECTED, license.getStatus());
        assertEquals(CaregiverStatus.NEEDS_MORE_INFORMATION, caregiver.getStatus());
        assertTrue(caregiver.isSuspectedLicenseFraud());
        verify(identityRoles).blockFraudRegistration(caregiver.getAccountId());
        verify(documents).save(license);
        verify(caregivers).save(caregiver);
    }

    @Test
    void medicalLicenseIsVerifiedOnlyAfterTwoIndependentLookups() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        VerificationDocument license = new VerificationDocument();
        license.setDocumentType(DocumentType.PRACTICE_LICENSE);
        license.setFileKey("private/front.png");
        license.setBackFileKey("private/back.png");
        license.setDocumentNumber("GPHN-123");
        license.setIssuingAuthority("Sở Y tế");
        license.setIssuedAt(java.time.LocalDate.of(2025, 1, 1));
        license.setExpiresAt(java.time.LocalDate.of(2028, 1, 1));
        license.setScopeServiceCodes("MED_001");
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(documents.findByCaregiverIdAndDocumentType(caregiverId, DocumentType.PRACTICE_LICENSE))
                .thenReturn(List.of(license));
        List<VerificationCheck> recorded = new ArrayList<>();
        when(checks.save(any(VerificationCheck.class))).thenAnswer(invocation -> {
            VerificationCheck check = invocation.getArgument(0);
            recorded.add(check);
            return check;
        });
        when(checks.findByCaregiverId(caregiverId)).thenAnswer(invocation -> recorded);
        MockMultipartFile evidence = new MockMultipartFile("evidence", "lookup.png", "image/png", new byte[] {1, 2});

        service.recordLicenseCheck(
                caregiverId, UUID.randomUUID(), "https://so-y-te.example/lookup", "MATCHED", evidence);
        assertFalse(license.getStatus() == DocumentStatus.VERIFIED);

        service.recordLicenseCheck(
                caregiverId, UUID.randomUUID(), "https://so-y-te.example/lookup", "MATCHED", evidence);
        assertEquals(DocumentStatus.VERIFIED, license.getStatus());
    }

    @Test
    void licenseLookupRequiresEvidenceBeforeRecording() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setAccountId(UUID.randomUUID());
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.recordLicenseCheck(
                        caregiverId, UUID.randomUUID(), "https://so-y-te.example", "MATCHED", null));

        assertEquals("LICENSE_LOOKUP_EVIDENCE_INVALID", error.getErrorCode());
        verifyNoInteractions(checks);
    }

    @Test
    void adminCannotApproveLicenseWithoutBothSidesAndMedicalScope() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        VerificationDocument license = new VerificationDocument();
        license.setDocumentType(DocumentType.PRACTICE_LICENSE);
        license.setFileKey("private/front.png");
        license.setDocumentNumber("GPHN-123");
        license.setIssuingAuthority("Sở Y tế");
        license.setIssuedAt(java.time.LocalDate.of(2025, 1, 1));
        license.setExpiresAt(java.time.LocalDate.of(2028, 1, 1));
        license.setScopeServiceCodes("MED_001");
        when(documents.findByCaregiverIdAndDocumentType(caregiverId, DocumentType.PRACTICE_LICENSE))
                .thenReturn(List.of(license));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.recordCheck(
                        caregiverId,
                        UUID.randomUUID(),
                        new RecordCheckRequest("PRACTICE_LICENSE", "PASS", null, null)));
        assertEquals("PRACTICE_LICENSE_INCOMPLETE", error.getErrorCode());
        verifyNoInteractions(checks);
    }

    @Test
    void verificationQueueSlaCountsWorkingDaysRatherThanCalendarDays() {
        assertEquals(
                1,
                VerificationServiceImpl.waitingBusinessDays(
                        Instant.parse("2026-12-25T03:00:00Z"), Instant.parse("2026-12-28T03:00:00Z")));
        assertEquals(
                3,
                VerificationServiceImpl.waitingBusinessDays(
                        Instant.parse("2026-12-23T03:00:00Z"), Instant.parse("2026-12-28T03:00:00Z")));
    }

    @Test
    void returningProfileRequiresAnItemReasonAndNotifiesApplicant() {
        UUID caregiverId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(accountId);
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        VerificationDocument document = new VerificationDocument();
        document.setDocumentType(DocumentType.IDENTITY_FRONT);
        when(documents.findByCaregiverId(caregiverId)).thenReturn(List.of(document));

        BusinessException missing = assertThrows(
                BusinessException.class,
                () -> service.reject(
                        caregiverId, UUID.randomUUID(), new RejectVerificationRequest("Bổ sung", Map.of())));
        assertEquals("VERIFICATION_ITEM_REASON_REQUIRED", missing.getErrorCode());

        service.reject(
                caregiverId,
                UUID.randomUUID(),
                new RejectVerificationRequest("Bổ sung", Map.of("IDENTITY_FRONT", "Ảnh chưa rõ nét")));
        assertEquals(DocumentStatus.REJECTED, document.getStatus());
        assertEquals("Ảnh chưa rõ nét", document.getRejectReason());
        verify(outbox)
                .record(
                        org.mockito.ArgumentMatchers.eq("Caregiver"),
                        org.mockito.ArgumentMatchers.eq(caregiverId),
                        org.mockito.ArgumentMatchers.eq("caregiver.verification-updated"),
                        org.mockito.ArgumentMatchers.argThat(payload -> payload instanceof Map<?, ?> values
                                && accountId.equals(values.get("caregiverAccountId"))
                                && "NEEDS_MORE_INFORMATION".equals(values.get("status"))));
    }

    @Test
    void returnsNoVerificationQueueItemsWhenThereAreNoCaregivers() {
        when(caregivers.findAll()).thenReturn(List.of());

        assertTrue(service.queue(new vn.homecare.caregiver.dto.request.VerificationQueueRequest(null, null, 0, 20))
                .isEmpty());
    }

    @Test
    void verificationRejectionCannotClearPermanentRevocation() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.REVOKED);
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.reject(
                        caregiverId, UUID.randomUUID(), new RejectVerificationRequest("Bổ sung hồ sơ", Map.of())));

        assertEquals("CAREGIVER_SUSPENSION_ACTIVE", error.getErrorCode());
        assertEquals(CaregiverStatus.REVOKED, caregiver.getStatus());
        verifyNoInteractions(audit);
    }

    @Test
    void temporarySuspensionRequiresFutureEndAndPermanentRevocationHasNoEnd() {
        UUID caregiverId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();

        BusinessException missingEnd = assertThrows(
                BusinessException.class,
                () -> service.suspend(caregiverId, adminId, "FRAUD:Giả mạo", false, null, false));
        BusinessException pastEnd = assertThrows(
                BusinessException.class,
                () -> service.suspend(
                        caregiverId,
                        adminId,
                        "FRAUD:Giả mạo",
                        false,
                        Instant.now().minusSeconds(1),
                        false));
        BusinessException permanentWithEnd = assertThrows(
                BusinessException.class,
                () -> service.suspend(
                        caregiverId,
                        adminId,
                        "FRAUD:Giả mạo",
                        true,
                        Instant.now().plusSeconds(3600),
                        false));

        assertEquals("SUSPENSION_DURATION_INVALID", missingEnd.getErrorCode());
        assertEquals("SUSPENSION_DURATION_INVALID", pastEnd.getErrorCode());
        assertEquals("SUSPENSION_DURATION_INVALID", permanentWithEnd.getErrorCode());
        verifyNoInteractions(caregivers);
    }

    @Test
    void expiredSuspensionQueuesPartnerReviewWithoutRestoringRole() {
        UUID caregiverId = UUID.randomUUID();
        UUID partnerId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setPartnerOrgId(partnerId);
        caregiver.setStatus(CaregiverStatus.SUSPENDED);
        CaregiverSuspension suspension = new CaregiverSuspension();
        suspension.setId(UUID.randomUUID());
        suspension.setCaregiverId(caregiverId);
        suspension.setSuspendedUntil(Instant.now().minusSeconds(60));
        when(suspensions.findByPermanentFalseAndSuspendedUntilLessThanEqual(any()))
                .thenReturn(List.of(suspension));
        when(suspensions.findFirstByCaregiverIdOrderBySuspendedAtDesc(caregiverId))
                .thenReturn(Optional.of(suspension));
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(affiliations.findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "PENDING"))
                .thenReturn(Optional.empty());

        service.reviewExpiredSuspensions();

        assertEquals(CaregiverStatus.AWAITING_PARTNER_APPROVAL, caregiver.getStatus());
        verify(affiliations)
                .save(org.mockito.ArgumentMatchers.argThat(
                        application -> caregiverId.equals(application.getCaregiverId())
                                && partnerId.equals(application.getPartnerOrgId())
                                && "PENDING".equals(application.getStatus())));
        verifyNoInteractions(identityRoles);
    }

    @Test
    void repeatedPartnerReapprovalDoesNotCreateAnotherApplication() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setPartnerOrgId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.SUSPENDED);
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(affiliations.findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "PENDING"))
                .thenReturn(Optional.of(new StaffAffiliation()));

        service.queuePartnerReapproval(caregiverId);
        service.queuePartnerReapproval(caregiverId);

        assertEquals(CaregiverStatus.AWAITING_PARTNER_APPROVAL, caregiver.getStatus());
        org.mockito.Mockito.verify(affiliations, org.mockito.Mockito.never()).save(any());
        verifyNoInteractions(identityRoles);
    }

    @Test
    void suspensionEndsCurrentAffiliationRevokesRoleAndPublishesReplacementEvent() {
        UUID caregiverId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(accountId);
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        StaffAffiliation active = new StaffAffiliation();
        active.setStatus("ACTIVE");
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(affiliations.findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "ACTIVE"))
                .thenReturn(Optional.of(active));

        service.suspend(caregiverId, UUID.randomUUID(), "FRAUD:Đã xác minh gian lận", true, null, true);

        assertEquals(CaregiverStatus.REVOKED, caregiver.getStatus());
        assertEquals("ENDED", active.getStatus());
        verify(identityRoles).revokeRole(accountId, "CAREGIVER", "CAREGIVER_SUSPENDED:FRAUD:Đã xác minh gian lận");
        verify(outbox)
                .record(
                        org.mockito.ArgumentMatchers.eq("Caregiver"),
                        org.mockito.ArgumentMatchers.eq(caregiverId),
                        org.mockito.ArgumentMatchers.eq("caregiver.suspended"),
                        org.mockito.ArgumentMatchers.argThat(payload -> payload instanceof Map<?, ?> values
                                && Boolean.TRUE.equals(values.get("paymentDispute"))));
    }

    @Test
    void latestFailedCriminalRecordCheckBlocksVerification() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        when(caregivers.findById(caregiverId)).thenReturn(java.util.Optional.of(caregiver));
        VerificationDocument document = new VerificationDocument();
        document.setDocumentType(DocumentType.CRIMINAL_RECORD);
        document.setStatus(DocumentStatus.VERIFIED);
        when(documents.findByCaregiverId(caregiverId)).thenReturn(List.of(document));
        VerificationCheck passed = new VerificationCheck();
        passed.setCheckType(CheckType.CRIMINAL_RECORD);
        passed.setResult("PASS");
        passed.setCheckedAt(Instant.parse("2026-01-01T00:00:00Z"));
        VerificationCheck failed = new VerificationCheck();
        failed.setCheckType(CheckType.CRIMINAL_RECORD);
        failed.setResult("FAIL");
        failed.setCheckedAt(Instant.parse("2026-02-01T00:00:00Z"));
        when(checks.findByCaregiverId(caregiverId)).thenReturn(List.of(passed));
        assertFalse(service.detail(caregiverId).checklist().contains("CRIMINAL_RECORD"));

        when(checks.findByCaregiverId(caregiverId)).thenReturn(List.of(passed, failed));
        assertTrue(service.detail(caregiverId).checklist().contains("CRIMINAL_RECORD"));
    }

    @Test
    void sensitiveCheckStoresOnlyResultAndNoFreeTextNote() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        when(caregivers.findById(caregiverId)).thenReturn(java.util.Optional.of(caregiver));
        when(checks.save(any())).thenAnswer(call -> call.getArgument(0));

        var result = service.recordCheck(
                caregiverId,
                UUID.randomUUID(),
                new RecordCheckRequest("HEALTH_CERTIFICATE", "FAIL", null, "Chi tiết sức khỏe nhạy cảm"));

        assertNull(result.note());
    }

    @Test
    void failedCriminalCheckReturnsForResubmissionWithoutPersistingSensitiveReason() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        when(caregivers.findById(caregiverId)).thenReturn(java.util.Optional.of(caregiver));
        VerificationCheck failed = new VerificationCheck();
        failed.setCheckType(CheckType.CRIMINAL_RECORD);
        failed.setResult("FAIL");
        failed.setCheckedAt(Instant.now());
        when(checks.findByCaregiverId(caregiverId)).thenReturn(List.of(failed));
        VerificationDocument document = new VerificationDocument();
        document.setDocumentType(DocumentType.CRIMINAL_RECORD);
        when(documents.findByCaregiverId(caregiverId)).thenReturn(List.of(document));

        var response = service.reject(
                caregiverId,
                UUID.randomUUID(),
                new RejectVerificationRequest(
                        "Chi tiết tiền án nhạy cảm", Map.of("CRIMINAL_RECORD", "Chi tiết tiền án nhạy cảm")));

        assertEquals(CaregiverStatus.NEEDS_MORE_INFORMATION, caregiver.getStatus());
        assertEquals(List.of("VERIFICATION_DOCUMENT_NOT_CLEAR"), response.missingItems());
        assertEquals(DocumentStatus.REJECTED, document.getStatus());
        assertNull(document.getRejectReason());
        verify(audit)
                .record("CAREGIVER_VERIFICATION_RETURNED", "Caregiver", caregiverId, "VERIFICATION_DOCUMENT_NOT_CLEAR");
    }

    @Test
    void sensitiveCheckRejectsResultsOtherThanPassOrFail() {
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        when(caregivers.findById(caregiverId)).thenReturn(java.util.Optional.of(caregiver));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.recordCheck(
                        caregiverId,
                        UUID.randomUUID(),
                        new RecordCheckRequest("CRIMINAL_RECORD", "UNKNOWN", null, "detail")));
        assertEquals("CHECK_RESULT_INVALID", error.getErrorCode());
    }

    @Test
    void requiresCompletedCurrentCourseVersionBeforePartnerReview() {
        UUID caregiverId = UUID.randomUUID();
        TrainingCourse current = new TrainingCourse();
        current.setCourseCode("SAFETY");
        current.setCourseVersion(2);
        when(courses.findByActiveTrueOrderByCourseCodeAscCourseVersionDesc()).thenReturn(List.of(current));
        when(progress.findByCaregiverIdAndCourseCodeAndCourseVersion(caregiverId, "SAFETY", 2))
                .thenReturn(Optional.empty());

        assertFalse(service.hasCompletedActiveTraining(caregiverId));

        TrainingProgress completed = new TrainingProgress();
        completed.setCompletedAt(Instant.now());
        when(progress.findByCaregiverIdAndCourseCodeAndCourseVersion(caregiverId, "SAFETY", 2))
                .thenReturn(Optional.of(completed));

        assertTrue(service.hasCompletedActiveTraining(caregiverId));
    }

    @Test
    void refusesApprovalWhenNoTrainingCourseIsActive() {
        when(courses.findByActiveTrueOrderByCourseCodeAscCourseVersionDesc()).thenReturn(List.of());

        assertFalse(service.hasCompletedActiveTraining(UUID.randomUUID()));
    }

    @Test
    void verifiesOneWorkplaceOnlyWithEvidenceAndConfirmedReference() {
        UUID caregiverId = UUID.randomUUID();
        UUID historyId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        WorkHistory history = new WorkHistory();
        history.setId(historyId);
        history.setCaregiverId(caregiverId);
        history.setDocumentKey("private/evidence.pdf");
        history.setReferenceOneName("Ref One");
        history.setReferenceOnePhone("0900000001");
        when(workHistories.findById(historyId)).thenReturn(Optional.of(history));
        when(workHistories.save(history)).thenReturn(history);
        var confirmed = new ReviewWorkHistoryRequest.ReferenceCall("CONFIRMED", true, true, false, false);
        var unreachable = new ReviewWorkHistoryRequest.ReferenceCall("UNREACHABLE", null, null, null, null);

        var response = service.reviewWorkHistory(
                caregiverId,
                historyId,
                adminId,
                new ReviewWorkHistoryRequest("VERIFIED", true, confirmed, unreachable));

        assertEquals("VERIFIED", response.status());
        assertEquals(adminId, history.getReviewedBy());
        assertTrue(history.getReferenceReview().contains("employmentDatesConfirmed"));
        verify(audit).record("CAREGIVER_WORK_HISTORY_REVIEWED", "WorkHistory", historyId, "VERIFIED");
    }

    @Test
    void rejectsVerificationWithoutEvidenceOrConfirmedReference() {
        UUID caregiverId = UUID.randomUUID();
        UUID historyId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(UUID.randomUUID());
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        WorkHistory history = new WorkHistory();
        history.setId(historyId);
        history.setCaregiverId(caregiverId);
        when(workHistories.findById(historyId)).thenReturn(Optional.of(history));
        var confirmed = new ReviewWorkHistoryRequest.ReferenceCall("CONFIRMED", true, true, true, true);
        var unreachable = new ReviewWorkHistoryRequest.ReferenceCall("UNREACHABLE", null, null, null, null);

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.reviewWorkHistory(
                        caregiverId,
                        historyId,
                        UUID.randomUUID(),
                        new ReviewWorkHistoryRequest("VERIFIED", true, confirmed, unreachable)));
        assertEquals("WORK_HISTORY_EVIDENCE_INCOMPLETE", error.getErrorCode());
    }
}
