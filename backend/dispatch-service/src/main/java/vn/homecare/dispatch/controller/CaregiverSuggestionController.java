package vn.homecare.dispatch.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.dispatch.dto.response.CandidateScoreResponse;
import vn.homecare.dispatch.dto.response.ShiftOfferResponse;
import vn.homecare.dispatch.service.CaregiverSuggestionService;

@RestController
@RequestMapping("/api/v1/bookings/{bookingId}")
@PreAuthorize("hasRole('CUSTOMER')")
public class CaregiverSuggestionController {
    private final CaregiverSuggestionService suggestionService;

    public CaregiverSuggestionController(CaregiverSuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @GetMapping("/suggested-caregivers")
    public List<CandidateScoreResponse> suggested(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID bookingId) {
        return suggestionService.list(bookingId, accountId(jwt));
    }

    @PostMapping("/selected-caregiver")
    public ShiftOfferResponse select(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID bookingId,
            @Valid @org.springframework.web.bind.annotation.RequestBody
                    vn.homecare.dispatch.dto.request.SelectCaregiverRequest request) {
        return suggestionService.select(bookingId, accountId(jwt), request.caregiverId());
    }

    @GetMapping("/selected-caregiver/offer")
    public ShiftOfferResponse selectedOffer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID bookingId) {
        return suggestionService.selectedOffer(bookingId, accountId(jwt));
    }

    private static UUID accountId(Jwt jwt) {
        String value = jwt.getClaimAsString("accountId");
        return UUID.fromString(value == null ? jwt.getSubject() : value);
    }
}
