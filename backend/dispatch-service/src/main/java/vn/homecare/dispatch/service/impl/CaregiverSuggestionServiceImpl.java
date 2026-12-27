package vn.homecare.dispatch.service.impl;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.dispatch.client.BookingOwnershipClient;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.CandidateScoreResponse;
import vn.homecare.dispatch.dto.response.ShiftOfferResponse;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.service.CaregiverSuggestionService;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.OfferService;

@Service
public class CaregiverSuggestionServiceImpl implements CaregiverSuggestionService {
    private final BookingOwnershipClient bookingClient;
    private final DispatchRequestRepository dispatchRepository;
    private final MatchingService matchingService;
    private final OfferService offerService;

    public CaregiverSuggestionServiceImpl(
            BookingOwnershipClient bookingClient,
            DispatchRequestRepository dispatchRepository,
            MatchingService matchingService,
            OfferService offerService) {
        this.bookingClient = bookingClient;
        this.dispatchRepository = dispatchRepository;
        this.matchingService = matchingService;
        this.offerService = offerService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateScoreResponse> list(UUID bookingId, UUID customerAccountId) {
        requireBookingAccess(bookingId, customerAccountId);
        return matchingService.candidatesForBooking(bookingId).stream()
                .map(this::toScore)
                .toList();
    }

    @Override
    @Transactional
    public ShiftOfferResponse select(UUID bookingId, UUID customerAccountId, UUID caregiverId) {
        requireBookingAccess(bookingId, customerAccountId);
        DispatchRequest dispatch = dispatchRepository.findByBookingId(bookingId).stream()
                .filter(r -> r.getStatus() != DispatchStatus.ASSIGNED
                        && r.getStatus() != DispatchStatus.CANCELLED
                        && r.getStatus() != DispatchStatus.REPLACED)
                .min(java.util.Comparator.comparing(DispatchRequest::getStartAt))
                .orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        boolean suggested = matchingService.candidatesForBooking(bookingId).stream()
                .limit(5)
                .anyMatch(item -> item.caregiverId().equals(caregiverId));
        if (!suggested) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "CAREGIVER_NOT_SUGGESTED",
                    "Nhân viên không còn trong danh sách gợi ý của ca này.");
        }
        CandidateResponse candidate = matchingService.candidates(dispatch.getShiftId()).stream()
                .filter(item -> item.caregiverId().equals(caregiverId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "CAREGIVER_NOT_ELIGIBLE",
                        "Nhân viên không còn phù hợp với ca này."));
        return offerService.sendSelected(dispatch, candidate);
    }

    @Override
    @Transactional(readOnly = true)
    public ShiftOfferResponse selectedOffer(UUID bookingId, UUID customerAccountId) {
        requireBookingAccess(bookingId, customerAccountId);
        DispatchRequest dispatch = dispatchRepository.findByBookingId(bookingId).stream()
                .filter(r -> r.getSelectedCaregiverId() != null && r.getStatus() != DispatchStatus.CANCELLED)
                .min(java.util.Comparator.comparing(DispatchRequest::getStartAt))
                .orElseThrow(() -> notFound("SELECTED_OFFER_NOT_FOUND"));
        return offerService.selectedFor(dispatch);
    }

    private void requireBookingAccess(UUID bookingId, UUID customerAccountId) {
        if (!bookingClient.canSelectCaregiver(bookingId, customerAccountId)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy lịch đặt.");
        }
    }

    private CandidateScoreResponse toScore(CandidateResponse candidate) {
        return new CandidateScoreResponse(
                candidate.caregiverId(),
                candidate.caregiverType(),
                candidate.level(),
                candidate.ratingAverage(),
                candidate.reputationScore(),
                candidate.distanceKm(),
                candidate.matchScore(),
                candidate.matchedSkills(),
                candidate.probation(),
                candidate.verified(),
                candidate.licenseValid(),
                List.of(),
                null,
                null);
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy ca điều phối.");
    }
}
