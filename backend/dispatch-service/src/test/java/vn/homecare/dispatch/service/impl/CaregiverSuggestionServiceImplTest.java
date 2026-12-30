package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.dispatch.client.BookingOwnershipClient;
import vn.homecare.dispatch.dto.response.ShiftOfferResponse;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.OfferService;

class CaregiverSuggestionServiceImplTest {
    private final BookingOwnershipClient bookingClient = mock(BookingOwnershipClient.class);
    private final MatchingService matchingService = mock(MatchingService.class);
    private final OfferService offerService = mock(OfferService.class);
    private final DispatchRequestRepository dispatchRepository = mock(DispatchRequestRepository.class);
    private final CaregiverSuggestionServiceImpl service =
            new CaregiverSuggestionServiceImpl(bookingClient, dispatchRepository, matchingService, offerService);

    @Test
    void customerSuggestionsNeverExposeCaregiverHomeCoordinates() {
        UUID bookingId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(bookingClient.canSelectCaregiver(bookingId, accountId)).thenReturn(true);
        when(matchingService.candidatesForBooking(bookingId))
                .thenReturn(java.util.List.of(new vn.homecare.dispatch.dto.response.CandidateResponse(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "CAREGIVER",
                        "C2",
                        null,
                        4.8,
                        80,
                        2.0,
                        90.0,
                        java.util.List.of(),
                        false,
                        true,
                        true,
                        10.8,
                        106.6)));

        var suggestions = service.list(bookingId, accountId);

        assertEquals(1, suggestions.size());
        org.junit.jupiter.api.Assertions.assertNull(suggestions.getFirst().latitude());
        org.junit.jupiter.api.Assertions.assertNull(suggestions.getFirst().longitude());
    }

    @Test
    void hidesSuggestionsWhenBookingOwnershipIsDenied() {
        UUID bookingId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(bookingClient.canSelectCaregiver(bookingId, accountId)).thenReturn(false);

        BusinessException error = assertThrows(BusinessException.class, () -> service.list(bookingId, accountId));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        assertEquals("BOOKING_NOT_FOUND", error.getErrorCode());
        verifyNoInteractions(matchingService, dispatchRepository, offerService);
    }

    @Test
    void customerCanSeeSelectedOfferOutcomeAfterOwnershipCheck() {
        UUID bookingId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        DispatchRequest dispatch = new DispatchRequest();
        dispatch.setId(UUID.randomUUID());
        dispatch.setSelectedCaregiverId(UUID.randomUUID());
        dispatch.setStartAt(java.time.Instant.now());
        dispatch.setStatus(DispatchStatus.SEARCHING);
        ShiftOfferResponse declined = new ShiftOfferResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                bookingId,
                "CARE",
                null,
                null,
                "DECLINED",
                null,
                null,
                null,
                null,
                null);
        when(bookingClient.canSelectCaregiver(bookingId, accountId)).thenReturn(true);
        when(dispatchRepository.findByBookingId(bookingId)).thenReturn(List.of(dispatch));
        when(offerService.selectedFor(dispatch)).thenReturn(declined);

        assertEquals("DECLINED", service.selectedOffer(bookingId, accountId).status());
        verify(offerService).selectedFor(dispatch);
    }

    @Test
    void selectedOfferDoesNotRevealAnotherCustomersBooking() {
        UUID bookingId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(bookingClient.canSelectCaregiver(bookingId, accountId)).thenReturn(false);

        BusinessException error =
                assertThrows(BusinessException.class, () -> service.selectedOffer(bookingId, accountId));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        verifyNoInteractions(dispatchRepository, offerService);
    }

    @Test
    void cannotSelectCaregiverOutsideSuggestedTopFive() {
        UUID bookingId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        DispatchRequest dispatch = new DispatchRequest();
        dispatch.setId(UUID.randomUUID());
        dispatch.setShiftId(UUID.randomUUID());
        dispatch.setStartAt(java.time.Instant.now());
        when(bookingClient.canSelectCaregiver(bookingId, accountId)).thenReturn(true);
        when(dispatchRepository.findByBookingId(bookingId)).thenReturn(List.of(dispatch));
        when(matchingService.candidatesForBooking(bookingId)).thenReturn(List.of());

        BusinessException error =
                assertThrows(BusinessException.class, () -> service.select(bookingId, accountId, UUID.randomUUID()));

        assertEquals("CAREGIVER_NOT_SUGGESTED", error.getErrorCode());
        verifyNoInteractions(offerService);
    }
}
