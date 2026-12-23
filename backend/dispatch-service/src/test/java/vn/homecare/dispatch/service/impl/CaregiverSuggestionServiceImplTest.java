package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.dispatch.client.BookingOwnershipClient;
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
    void hidesSuggestionsWhenBookingOwnershipIsDenied() {
        UUID bookingId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(bookingClient.canSelectCaregiver(bookingId, accountId)).thenReturn(false);

        BusinessException error = assertThrows(BusinessException.class, () -> service.list(bookingId, accountId));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        assertEquals("BOOKING_NOT_FOUND", error.getErrorCode());
        verifyNoInteractions(matchingService, dispatchRepository, offerService);
    }
}
