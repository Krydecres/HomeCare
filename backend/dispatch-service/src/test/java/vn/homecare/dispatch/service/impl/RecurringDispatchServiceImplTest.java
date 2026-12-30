package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.entity.DispatchPreference;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.event.BookingConfirmedEvent;
import vn.homecare.dispatch.repository.DispatchPreferenceRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.service.MatchingService;

class RecurringDispatchServiceImplTest {
    private final DispatchPreferenceRepository preferences = mock(DispatchPreferenceRepository.class);
    private final DispatchRequestRepository requests = mock(DispatchRequestRepository.class);
    private final MatchingService matching = mock(MatchingService.class);
    private final OutboxEventRecorder outbox = mock(OutboxEventRecorder.class);
    private final RecurringDispatchServiceImpl service =
            new RecurringDispatchServiceImpl(preferences, requests, matching, outbox, mock(AuditEventRecorder.class));

    @Test
    void recurringBookingStoresCustomerConsentBeforeMatching() {
        UUID bookingId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        service.onBookingConfirmed(new BookingConfirmedEvent(
                bookingId,
                "BK-000001",
                customerId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "RECURRING",
                "21550",
                Instant.now(),
                2,
                null,
                true,
                List.of()));
        ArgumentCaptor<DispatchPreference> saved = ArgumentCaptor.forClass(DispatchPreference.class);
        verify(preferences).save(saved.capture());
        assertEquals(bookingId, saved.getValue().getBookingId());
        assertEquals(customerId, saved.getValue().getCustomerAccountId());
        assertEquals(true, saved.getValue().isAcceptBackupCaregiver());
    }

    @Test
    void firstAcceptedShiftSelectsPrimaryAndProposesBackupOnlyWithConsent() {
        UUID bookingId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        UUID backupId = UUID.randomUUID();
        UUID backupAccountId = UUID.randomUUID();
        DispatchPreference preference = preference(bookingId, primaryId, true);
        preference.setPrimaryCaregiverId(null);
        when(preferences.findByBookingId(bookingId)).thenReturn(Optional.of(preference));
        when(matching.assessCandidates(shiftId))
                .thenReturn(List.of(new vn.homecare.dispatch.dto.response.CandidateAssessmentResponse(
                        new CandidateResponse(
                                backupId,
                                backupAccountId,
                                "CARE",
                                "C1",
                                null,
                                4.8,
                                90,
                                2.0,
                                90.0,
                                List.of(),
                                false,
                                true,
                                true,
                                null,
                                null),
                        List.of())));

        service.onAssigned(bookingId, shiftId, primaryId);

        assertEquals(primaryId, preference.getPrimaryCaregiverId());
        assertEquals(backupId, preference.getBackupCaregiverId());
        verify(matching).activatePending(bookingId);
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(outbox)
                .record(
                        eq("DispatchPreference"),
                        eq(preference.getId()),
                        eq("dispatch.recurring-backup-proposed"),
                        payload.capture());
        assertEquals(backupId, ((Map<?, ?>) payload.getValue()).get("backupCaregiverId"));
    }

    @Test
    void ineligibleCandidateIsNotIntroducedAsBackup() {
        UUID bookingId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        DispatchPreference preference = preference(bookingId, null, true);
        when(preferences.findByBookingId(bookingId)).thenReturn(Optional.of(preference));
        var candidate = new CandidateResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "CARE",
                "C1",
                null,
                4.8,
                90,
                2.0,
                90.0,
                List.of(),
                false,
                true,
                true,
                null,
                null);
        when(matching.assessCandidates(shiftId))
                .thenReturn(List.of(new vn.homecare.dispatch.dto.response.CandidateAssessmentResponse(
                        candidate, List.of("WORK_LIMIT_EXCEEDED"))));

        service.onAssigned(bookingId, shiftId, primaryId);

        assertEquals(null, preference.getBackupCaregiverId());
        verify(outbox, never()).record(any(), any(), eq("dispatch.recurring-backup-proposed"), any());
    }

    @Test
    void primaryCannotLeaveChainWithLessThanSevenDaysNotice() {
        UUID bookingId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        when(preferences.findByBookingId(bookingId)).thenReturn(Optional.of(preference(bookingId, primaryId, true)));
        when(requests.findByBookingId(bookingId))
                .thenReturn(List.of(assigned(bookingId, primaryId, Instant.now().plusSeconds(6 * 86400L))));

        BusinessException error = assertThrows(BusinessException.class, () -> service.leaveChain(bookingId, primaryId));
        assertEquals("RECURRING_NOTICE_TOO_SHORT", error.getErrorCode());
        verify(matching, never()).blockCaregiverForBooking(any(), any(), any());
    }

    @Test
    void primaryLeavesFutureShiftsAndPrioritizesBackup() {
        UUID bookingId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        UUID backupId = UUID.randomUUID();
        DispatchPreference preference = preference(bookingId, primaryId, true);
        preference.setBackupCaregiverId(backupId);
        when(preferences.findByBookingId(bookingId)).thenReturn(Optional.of(preference));
        DispatchRequest future = assigned(bookingId, primaryId, Instant.now().plusSeconds(8 * 86400L));
        when(requests.findByBookingId(bookingId)).thenReturn(List.of(future));

        service.leaveChain(bookingId, primaryId);

        assertEquals(null, preference.getPrimaryCaregiverId());
        verify(matching).blockCaregiverForBooking(bookingId, primaryId, backupId);
        verify(outbox)
                .record(eq("DispatchPreference"), eq(preference.getId()), eq("dispatch.recurring-primary-left"), any());
    }

    private static DispatchPreference preference(UUID bookingId, UUID primaryId, boolean consent) {
        DispatchPreference preference = new DispatchPreference();
        preference.setId(UUID.randomUUID());
        preference.setBookingId(bookingId);
        preference.setCustomerAccountId(UUID.randomUUID());
        preference.setPrimaryCaregiverId(primaryId);
        preference.setAcceptBackupCaregiver(consent);
        return preference;
    }

    private static DispatchRequest assigned(UUID bookingId, UUID caregiverId, Instant startAt) {
        DispatchRequest request = new DispatchRequest();
        request.setShiftId(UUID.randomUUID());
        request.setBookingId(bookingId);
        request.setSelectedCaregiverId(caregiverId);
        request.setStatus(DispatchStatus.ASSIGNED);
        request.setStartAt(startAt);
        return request;
    }
}
