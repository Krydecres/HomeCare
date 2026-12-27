package vn.homecare.dispatch.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.homecare.dispatch.dto.request.DeclineOfferRequest;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.ShiftOfferResponse;
import vn.homecare.dispatch.entity.DispatchRequest;

public interface OfferService {
    List<ShiftOfferResponse> mine(UUID caregiverId);

    ShiftOfferResponse accept(UUID offerId, UUID caregiverId);

    ShiftOfferResponse decline(UUID offerId, UUID caregiverId, DeclineOfferRequest request);

    ShiftOfferResponse send(DispatchRequest request, CandidateResponse candidate, Instant expiresAt);

    boolean hasActiveOffer(UUID dispatchRequestId, UUID caregiverId);

    ShiftOfferResponse sendSelected(DispatchRequest request, CandidateResponse candidate);

    ShiftOfferResponse selectedFor(DispatchRequest request);
}
