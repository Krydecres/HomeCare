package vn.homecare.dispatch.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.dispatch.dto.response.CandidateScoreResponse;
import vn.homecare.dispatch.dto.response.ShiftOfferResponse;

public interface CaregiverSuggestionService {
    List<CandidateScoreResponse> list(UUID bookingId, UUID customerAccountId);

    ShiftOfferResponse select(UUID bookingId, UUID customerAccountId, UUID caregiverId);

    ShiftOfferResponse selectedOffer(UUID bookingId, UUID customerAccountId);
}
