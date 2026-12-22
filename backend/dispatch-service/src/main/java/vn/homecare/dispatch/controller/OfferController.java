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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.dispatch.client.CaregiverAccountClient;
import vn.homecare.dispatch.dto.request.DeclineOfferRequest;
import vn.homecare.dispatch.dto.response.ShiftOfferResponse;
import vn.homecare.dispatch.service.OfferService;

@RestController
@RequestMapping("/api/v1/offers")
@PreAuthorize("hasRole('CAREGIVER')")
public class OfferController {
    private final OfferService offerService;
    private final CaregiverAccountClient caregiverAccountClient;

    public OfferController(OfferService offerService, CaregiverAccountClient caregiverAccountClient) {
        this.offerService = offerService;
        this.caregiverAccountClient = caregiverAccountClient;
    }

    @GetMapping("/me")
    public List<ShiftOfferResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return offerService.mine(caregiverId(jwt));
    }

    @PostMapping("/{id}/acceptance")
    public ShiftOfferResponse accept(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return offerService.accept(id, caregiverId(jwt));
    }

    @PostMapping("/{id}/decline")
    public ShiftOfferResponse decline(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody DeclineOfferRequest request) {
        return offerService.decline(id, caregiverId(jwt), request);
    }

    private UUID caregiverId(Jwt jwt) {
        String accountId = jwt.getClaimAsString("accountId");
        return caregiverAccountClient.getCaregiverId(UUID.fromString(accountId == null ? jwt.getSubject() : accountId));
    }
}
