package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.dto.request.RecordCheckRequest;
import vn.homecare.caregiver.dto.request.RejectVerificationRequest;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CheckType;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.VerificationCheck;
import vn.homecare.caregiver.entity.VerificationDocument;
import vn.homecare.caregiver.mapper.CaregiverMapper;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.storage.FileStorageService;

class VerificationServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final VerificationCheckRepository checks = mock(VerificationCheckRepository.class);
    private final VerificationDocumentRepository documents = mock(VerificationDocumentRepository.class);
    private final AuditEventRecorder audit = mock(AuditEventRecorder.class);
    private final VerificationServiceImpl service = new VerificationServiceImpl(
            caregivers,
            documents,
            checks,
            mock(CaregiverSkillRepository.class),
            mock(CaregiverMapper.class),
            audit,
            mock(OutboxEventRecorder.class),
            mock(IdentityRoleClient.class),
            mock(CaregiverSuspensionRepository.class),
            mock(FileStorageService.class),
            "private-bucket",
            mock(vn.homecare.caregiver.repository.WorkHistoryRepository.class),
            mock(vn.homecare.caregiver.repository.StaffAffiliationRepository.class));

    @Test
    void returnsNoVerificationQueueItemsWhenThereAreNoCaregivers() {
        when(caregivers.findAll()).thenReturn(List.of());

        assertTrue(service.queue(new vn.homecare.caregiver.dto.request.VerificationQueueRequest(null, null, 0, 20))
                .isEmpty());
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
}
