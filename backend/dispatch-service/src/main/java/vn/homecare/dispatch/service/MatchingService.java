package vn.homecare.dispatch.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.homecare.dispatch.dto.request.CreateDispatchRequest;
import vn.homecare.dispatch.dto.response.CandidateAssessmentResponse;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.DispatchRequestResponse;

public interface MatchingService {
    DispatchRequestResponse createAndMatch(CreateDispatchRequest request);

    DispatchRequestResponse createPending(CreateDispatchRequest request);

    void activatePending(UUID bookingId);

    List<CandidateResponse> candidates(UUID shiftId);

    int countAvailable(UUID shiftId, Instant startAt, Instant endAt);

    List<CandidateAssessmentResponse> assessCandidates(UUID shiftId);

    List<CandidateResponse> candidatesForBooking(UUID bookingId);

    void retry(UUID dispatchRequestId);

    default void replace(UUID shiftId, String reasonCode) {
        replace(shiftId, reasonCode, null);
    }

    void replace(UUID shiftId, String reasonCode, UUID backupCaregiverId);

    void blockCaregiverForBooking(UUID bookingId, UUID caregiverId, UUID backupCaregiverId);

    void cancelBooking(UUID bookingId);

    void expireOffersAndRetrySearching();
}
