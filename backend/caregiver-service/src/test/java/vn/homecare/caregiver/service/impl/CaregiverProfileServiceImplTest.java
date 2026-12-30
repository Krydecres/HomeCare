package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.ResourceAccessException;
import vn.homecare.caregiver.client.BookingProfileAccessClient;
import vn.homecare.caregiver.client.EkycProvider;
import vn.homecare.caregiver.dto.request.EkycRequest;
import vn.homecare.caregiver.dto.request.ProfessionalDocumentDetails;
import vn.homecare.caregiver.dto.request.UpdateCaregiverProfileRequest;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverSkill;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.CheckType;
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
import vn.homecare.common.security.LookupHasher;
import vn.homecare.common.storage.FileStorageService;

class CaregiverProfileServiceImplTest {

    private final CaregiverRepository caregiverRepository = mock(CaregiverRepository.class);
    private final PartnerOrganizationRepository partnerOrganizationRepository =
            mock(PartnerOrganizationRepository.class);
    private final CaregiverSkillRepository skillRepository = mock(CaregiverSkillRepository.class);
    private final VerificationDocumentRepository documentRepository = mock(VerificationDocumentRepository.class);
    private final VerificationCheckRepository checkRepository = mock(VerificationCheckRepository.class);
    private final WorkHistoryRepository workHistoryRepository = mock(WorkHistoryRepository.class);
    private final TestAttemptRepository testAttemptRepository = mock(TestAttemptRepository.class);
    private final CaregiverMapper caregiverMapper = mock(CaregiverMapper.class);
    private final BookingProfileAccessClient bookingClient = mock(BookingProfileAccessClient.class);
    private final FileStorageService storage = mock(FileStorageService.class);
    private final EkycProvider ekycProvider = mock(EkycProvider.class);
    private final LookupHasher lookupHasher = mock(LookupHasher.class);

    private final CaregiverProfileServiceImpl service = new CaregiverProfileServiceImpl(
            caregiverRepository,
            partnerOrganizationRepository,
            skillRepository,
            documentRepository,
            checkRepository,
            workHistoryRepository,
            testAttemptRepository,
            caregiverMapper,
            bookingClient,
            ekycProvider,
            lookupHasher,
            storage,
            mock(IdentityImageCipher.class),
            "test-bucket");

    @Test
    void medicalLicenseRequiresBothImagesAndSavesApprovedScopeMetadata() throws Exception {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        caregiver.setCaregiverType(CaregiverType.NURSE_MEDICAL);
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(documentRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        var front = new MockMultipartFile("file", "front.png", "image/png", new byte[] {1, 2});
        var back = new MockMultipartFile("backFile", "back.png", "image/png", new byte[] {3, 4});
        var incomplete = new ProfessionalDocumentDetails("Sở Y tế", List.of("MED_001"), null, null, null, null);

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.uploadDocument(
                        accountId,
                        "PRACTICE_LICENSE",
                        "GPHN-123",
                        LocalDate.of(2025, 1, 1),
                        LocalDate.of(2028, 1, 1),
                        front,
                        incomplete));
        assertEquals("PRACTICE_LICENSE_INCOMPLETE", error.getErrorCode());
        verifyNoInteractions(storage);

        service.uploadDocument(
                accountId,
                "PRACTICE_LICENSE",
                "GPHN-123",
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2028, 1, 1),
                front,
                new ProfessionalDocumentDetails("Sở Y tế", List.of("med_001", "MED_001"), null, null, null, back));
        org.mockito.ArgumentCaptor<VerificationDocument> saved =
                org.mockito.ArgumentCaptor.forClass(VerificationDocument.class);
        verify(documentRepository).save(saved.capture());
        assertEquals("MED_001", saved.getValue().getScopeServiceCodes());
        assertEquals("Sở Y tế", saved.getValue().getIssuingAuthority());
        assertTrue(saved.getValue().getBackFileKey().endsWith("-back.png"));
        verify(storage, org.mockito.Mockito.times(2))
                .put(
                        org.mockito.Mockito.eq("test-bucket"),
                        org.mockito.Mockito.anyString(),
                        org.mockito.Mockito.any(byte[].class),
                        org.mockito.Mockito.eq("image/png"));
    }

    @Test
    void verificationStatusShowsOutstandingChecksAsWellAsDocuments() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        caregiver.setStatus(CaregiverStatus.PENDING_VERIFICATION);
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(documentRepository.findByCaregiverId(caregiver.getId())).thenReturn(List.of());
        VerificationCheck ekyc = new VerificationCheck();
        ekyc.setCheckType(CheckType.EKYC);
        ekyc.setResult("PASS");
        when(checkRepository.findByCaregiverId(caregiver.getId())).thenReturn(List.of(ekyc));

        var status = service.getVerificationStatus(accountId);

        assertTrue(status.missingItems().contains("IDENTITY_FRONT"));
        assertTrue(status.missingItems().contains("BANK_ACCOUNT"));
        assertTrue(!status.missingItems().contains("EKYC"));
    }

    @Test
    void revokedCaregiverCannotRestartEkycToClearPermanentBan() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        caregiver.setStatus(CaregiverStatus.REVOKED);
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.runEkyc(
                        accountId,
                        new EkycRequest(
                                UUID.randomUUID(),
                                UUID.randomUUID(),
                                UUID.randomUUID(),
                                "012345678901",
                                "Nhân viên",
                                LocalDate.of(1990, 1, 1))));

        assertEquals("CAREGIVER_REVOKED", error.getErrorCode());
        assertEquals(CaregiverStatus.REVOKED, caregiver.getStatus());
        verifyNoInteractions(documentRepository);
    }

    @Test
    void ekycRequiresMatchingNumbersOnBothOwnedDocuments() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(lookupHasher.hash("012345678901")).thenReturn("identity-hash");
        UUID frontId = UUID.randomUUID();
        UUID backId = UUID.randomUUID();
        UUID selfieId = UUID.randomUUID();
        var front = ekycDocument(
                caregiver.getId(), vn.homecare.caregiver.entity.DocumentType.IDENTITY_FRONT, "012345678901");
        var back = ekycDocument(
                caregiver.getId(), vn.homecare.caregiver.entity.DocumentType.IDENTITY_BACK, "999999999999");
        var selfie = ekycDocument(caregiver.getId(), vn.homecare.caregiver.entity.DocumentType.SELFIE, null);
        when(documentRepository.findById(frontId)).thenReturn(Optional.of(front));
        when(documentRepository.findById(backId)).thenReturn(Optional.of(back));
        when(documentRepository.findById(selfieId)).thenReturn(Optional.of(selfie));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.runEkyc(
                        accountId,
                        new EkycRequest(
                                frontId, backId, selfieId, "012345678901", "Nhân viên", LocalDate.of(1990, 1, 1))));

        assertEquals("EKYC_DOCUMENT_NUMBER_MISMATCH", error.getErrorCode());
        verifyNoInteractions(ekycProvider);
    }

    @Test
    void identityDocumentUploadRequiresImageAndTwelveDigitNumber() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        var pdf = new MockMultipartFile("file", "card.pdf", "application/pdf", new byte[] {1, 2});

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.uploadDocument(accountId, "IDENTITY_FRONT", "012345678901", null, null, pdf));

        assertEquals("IDENTITY_DOCUMENT_INVALID", error.getErrorCode());
        verifyNoInteractions(storage);
    }

    @Test
    void mockEkycNeverClaimsBiometricMatch() {
        var provider = new vn.homecare.caregiver.client.MockEkycProvider();
        var request = new EkycRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "012345678901",
                "Nhân viên",
                LocalDate.of(1990, 1, 1));

        var matchedDetails = provider.verify(request, "Nhân viên", LocalDate.of(1990, 1, 1));
        var mismatchedDetails = provider.verify(request, "Người khác", LocalDate.of(1990, 1, 1));

        assertEquals("MANUAL_REVIEW", matchedDetails.result());
        assertTrue(matchedDetails.manualReviewRequired());
        assertEquals("DETAILS_MISMATCH", mismatchedDetails.result());
        assertTrue(mismatchedDetails.manualReviewRequired());
    }

    private static VerificationDocument ekycDocument(
            UUID caregiverId, vn.homecare.caregiver.entity.DocumentType type, String number) {
        VerificationDocument document = new VerificationDocument();
        document.setCaregiverId(caregiverId);
        document.setDocumentType(type);
        document.setDocumentNumber(number);
        return document;
    }

    @Test
    void editingSelfReportedSkillsKeepsTestedBadge() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        CaregiverSkill tested = new CaregiverSkill();
        tested.setSkillCode("TEST_FIRST_AID");
        tested.setSource(SkillSource.TESTED);
        CaregiverSkill selfReported = new CaregiverSkill();
        selfReported.setSkillCode("BASIC_ADL");
        selfReported.setSource(SkillSource.SELF_REPORTED);
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(caregiverRepository.save(caregiver)).thenReturn(caregiver);
        when(skillRepository.findByCaregiverId(caregiver.getId())).thenReturn(List.of(tested, selfReported));

        service.updateMine(
                accountId,
                null,
                new UpdateCaregiverProfileRequest(
                        "Nhân viên",
                        LocalDate.of(1990, 1, 1),
                        null,
                        null,
                        null,
                        "CAREGIVER",
                        List.of("TEST_FIRST_AID", "BASIC_ADL"),
                        List.of(),
                        null));

        verify(skillRepository).deleteAll(List.of(selfReported));
        verify(skillRepository)
                .save(org.mockito.ArgumentMatchers.argThat(skill ->
                        skill.getSource() == SkillSource.SELF_REPORTED && "BASIC_ADL".equals(skill.getSkillCode())));
        org.mockito.Mockito.verify(skillRepository, org.mockito.Mockito.never())
                .save(org.mockito.ArgumentMatchers.argThat(skill -> "TEST_FIRST_AID".equals(skill.getSkillCode())));
    }

    @Test
    void savingDraftKeepsVerifiedWorkHistory() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        WorkHistory verified = new WorkHistory();
        verified.setOrganization("Bệnh viện A");
        verified.setFromDate(LocalDate.of(2020, 1, 1));
        verified.setVerified("VERIFIED");
        WorkHistory draft = new WorkHistory();
        draft.setOrganization("Cơ sở B");
        draft.setFromDate(LocalDate.of(2024, 1, 1));
        draft.setVerified("SELF_REPORTED");
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(caregiverRepository.save(caregiver)).thenReturn(caregiver);
        when(workHistoryRepository.findByCaregiverId(caregiver.getId())).thenReturn(List.of(verified, draft));

        service.updateMine(
                accountId,
                null,
                new UpdateCaregiverProfileRequest(
                        "Nhân viên",
                        LocalDate.of(1990, 1, 1),
                        null,
                        null,
                        null,
                        "CAREGIVER",
                        List.of(),
                        List.of(),
                        List.of(new UpdateCaregiverProfileRequest.WorkHistoryItem(
                                "Bệnh viện A",
                                null,
                                null,
                                LocalDate.of(2020, 1, 1),
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null))));

        verify(workHistoryRepository).deleteAll(List.of(draft));
        org.mockito.Mockito.verify(workHistoryRepository, org.mockito.Mockito.never())
                .save(any(WorkHistory.class));
    }

    @Test
    void hidesPublicProfileWhenBookingServiceDeniesAccess() {
        UUID accountId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        when(bookingClient.canViewCaregiverProfile(bookingId, accountId, caregiverId))
                .thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.getPublicProfile(accountId, bookingId, caregiverId));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals("CAREGIVER_PROFILE_NOT_FOUND", exception.getErrorCode());
        verifyNoInteractions(caregiverRepository);
    }

    @Test
    void returnsServiceUnavailableWhenBookingServiceCannotAuthorize() {
        UUID accountId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        when(bookingClient.canViewCaregiverProfile(bookingId, accountId, caregiverId))
                .thenThrow(new ResourceAccessException("booking service timeout"));

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.getPublicProfile(accountId, bookingId, caregiverId));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        assertEquals("BOOKING_AUTH_UNAVAILABLE", exception.getErrorCode());
        verifyNoInteractions(caregiverRepository);
    }

    @Test
    void refusesCriminalRecordIssuedMoreThanSixMonthsAgo() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        var file = new MockMultipartFile("file", "record.pdf", "application/pdf", new byte[] {1});

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.uploadDocument(
                        accountId,
                        "CRIMINAL_RECORD",
                        null,
                        LocalDate.now().minusMonths(6).minusDays(1),
                        null,
                        file));

        assertEquals("DOCUMENT_ISSUED_DATE_INVALID", error.getErrorCode());
        verifyNoInteractions(documentRepository);
    }

    @Test
    void refusesHealthCertificateWithoutIssueDate() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        var file = new MockMultipartFile("file", "health.pdf", "application/pdf", new byte[] {1});

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.uploadDocument(accountId, "HEALTH_CERTIFICATE", null, null, null, file));

        assertEquals("DOCUMENT_ISSUED_DATE_INVALID", error.getErrorCode());
        verifyNoInteractions(documentRepository);
    }

    @Test
    void limitsHealthCertificateRenewalToTwelveMonthsFromIssue() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(documentRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        var file = new MockMultipartFile("file", "health.pdf", "application/pdf", new byte[] {1});
        LocalDate issuedAt = LocalDate.now().minusMonths(2);

        var response =
                service.uploadDocument(accountId, "HEALTH_CERTIFICATE", null, issuedAt, issuedAt.plusYears(3), file);

        assertEquals(issuedAt.plusMonths(12), response.expiresAt());
    }

    @Test
    void selfieUploadSetsPrivatePortrait() throws Exception {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(documentRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(caregiverRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        var image = new java.awt.image.BufferedImage(320, 320, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", bytes);
        var file = new MockMultipartFile("file", "portrait.png", "image/png", bytes.toByteArray());

        service.uploadDocument(accountId, "SELFIE", null, null, null, file);

        assertTrue(caregiver.getPortraitKey().startsWith("caregivers/" + caregiver.getId() + "/verification/"));
        verify(caregiverRepository).save(caregiver);
    }

    @Test
    void publicProfileMasksNameAndShowsOnlyVerifiedExperience() {
        UUID accountId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setFullName("Nguyễn Thị Hồng");
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        caregiver.setCompletedShiftCount(120);
        WorkHistory verified = new WorkHistory();
        verified.setVerified("VERIFIED");
        verified.setFromDate(LocalDate.of(2020, 1, 1));
        verified.setToDate(LocalDate.of(2025, 1, 1));
        WorkHistory overlapping = new WorkHistory();
        overlapping.setVerified("VERIFIED");
        overlapping.setFromDate(LocalDate.of(2023, 1, 1));
        overlapping.setToDate(LocalDate.of(2024, 1, 1));
        WorkHistory selfReported = new WorkHistory();
        selfReported.setVerified("SELF_REPORTED");
        selfReported.setFromDate(LocalDate.of(2010, 1, 1));
        selfReported.setToDate(LocalDate.of(2020, 1, 1));
        when(bookingClient.canViewCaregiverProfile(bookingId, accountId, caregiverId))
                .thenReturn(true);
        when(caregiverRepository.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(workHistoryRepository.findByCaregiverId(caregiverId))
                .thenReturn(List.of(verified, overlapping, selfReported));
        CaregiverSkill verifiedSkill = new CaregiverSkill();
        verifiedSkill.setSkillCode("VITAL_SIGNS");
        verifiedSkill.setSource(SkillSource.VERIFIED);
        CaregiverSkill unverifiedSkill = new CaregiverSkill();
        unverifiedSkill.setSkillCode("SURGERY");
        unverifiedSkill.setSource(SkillSource.SELF_REPORTED);
        when(skillRepository.findByCaregiverId(caregiverId)).thenReturn(List.of(verifiedSkill, unverifiedSkill));

        var profile = service.getPublicProfile(accountId, bookingId, caregiverId);

        assertEquals("Nguyễn Thị H.", profile.displayName());
        assertEquals(5, profile.verifiedYearsExperience());
        assertTrue(profile.badges().contains("EXPERIENCE_VERIFIED:5"));
        assertEquals(List.of("VITAL_SIGNS"), profile.verifiedSkills());
        assertEquals(120, profile.completedShiftCount());
    }

    @Test
    void evidenceUploadIsScopedToTheApplicantAndStoredPrivately() {
        UUID accountId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        UUID historyId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(accountId);
        WorkHistory history = new WorkHistory();
        history.setId(historyId);
        history.setCaregiverId(caregiverId);
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(workHistoryRepository.findById(historyId)).thenReturn(Optional.of(history));
        when(workHistoryRepository.save(history)).thenReturn(history);
        MockMultipartFile file = new MockMultipartFile("file", "proof.pdf", "application/pdf", new byte[] {1, 2});

        service.uploadWorkHistoryEvidence(accountId, historyId, "LABOR_CONTRACT", file);

        assertTrue(history.getDocumentKey().startsWith("caregivers/" + caregiverId + "/work-histories/"));
        assertEquals("LABOR_CONTRACT", history.getEvidenceType());
        verify(storage)
                .put(
                        org.mockito.ArgumentMatchers.eq("test-bucket"),
                        org.mockito.ArgumentMatchers.eq(history.getDocumentKey()),
                        org.mockito.ArgumentMatchers.any(byte[].class),
                        org.mockito.ArgumentMatchers.eq("application/pdf"));
    }

    @Test
    void editingSavedWorkplaceKeepsItsPrivateEvidence() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        WorkHistory history = new WorkHistory();
        history.setId(UUID.randomUUID());
        history.setOrganization("Cơ sở A");
        history.setFromDate(LocalDate.of(2020, 1, 1));
        history.setVerified("SELF_REPORTED");
        history.setDocumentKey("private/evidence.pdf");
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(caregiverRepository.save(caregiver)).thenReturn(caregiver);
        when(workHistoryRepository.findByCaregiverId(caregiver.getId())).thenReturn(List.of(history));

        service.updateMine(
                accountId,
                null,
                new UpdateCaregiverProfileRequest(
                        "Nhân viên",
                        LocalDate.of(1990, 1, 1),
                        null,
                        null,
                        null,
                        "CAREGIVER",
                        List.of(),
                        List.of(),
                        List.of(new UpdateCaregiverProfileRequest.WorkHistoryItem(
                                history.getId(),
                                "Cơ sở A mới",
                                null,
                                null,
                                LocalDate.of(2020, 2, 1),
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null))));

        assertEquals("Cơ sở A mới", history.getOrganization());
        assertEquals("private/evidence.pdf", history.getDocumentKey());
        verify(workHistoryRepository).save(history);
        verify(workHistoryRepository).deleteAll(List.of());
    }

    @Test
    void anotherApplicantsWorkEvidenceCannotBeReplaced() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        WorkHistory foreign = new WorkHistory();
        foreign.setCaregiverId(UUID.randomUUID());
        UUID historyId = UUID.randomUUID();
        when(caregiverRepository.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(workHistoryRepository.findById(historyId)).thenReturn(Optional.of(foreign));

        var error = assertThrows(
                vn.homecare.common.exception.BusinessException.class,
                () -> service.uploadWorkHistoryEvidence(
                        accountId,
                        historyId,
                        "LABOR_CONTRACT",
                        new MockMultipartFile("file", "proof.pdf", "application/pdf", new byte[] {1})));

        assertEquals("WORK_HISTORY_NOT_FOUND", error.getErrorCode());
        verifyNoInteractions(storage);
    }
}
