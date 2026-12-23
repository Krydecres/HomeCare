package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.ResourceAccessException;
import vn.homecare.caregiver.client.BookingProfileAccessClient;
import vn.homecare.caregiver.client.EkycProvider;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.mapper.CaregiverMapper;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.TestAttemptRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.repository.WorkHistoryRepository;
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
            mock(EkycProvider.class),
            mock(LookupHasher.class),
            mock(FileStorageService.class),
            "test-bucket");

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
}
