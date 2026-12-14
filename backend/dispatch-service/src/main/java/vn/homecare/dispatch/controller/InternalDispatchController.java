package vn.homecare.dispatch.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.dispatch.dto.request.CreateDispatchRequest;
import vn.homecare.dispatch.dto.response.DispatchRequestResponse;
import vn.homecare.dispatch.service.MatchingService;

@RestController
@RequestMapping("/internal/v1/dispatch-requests")
@PreAuthorize("hasRole('SYSTEM')")
public class InternalDispatchController {
    private final MatchingService matchingService;

    public InternalDispatchController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public DispatchRequestResponse create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateDispatchRequest request) {
        if (!"booking-service".equals(jwt.getClaimAsString("azp"))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CALLER_NOT_ALLOWED", "Ứng dụng gọi không được phép.");
        }
        var result = matchingService.createAndMatch(request);
        return new DispatchRequestResponse(result.getId(), result.getShiftId(), result.getBookingId(),
                result.getStatus().name(), result.getRadiusKm(), result.getAttempt(), result.isUrgent(),
                result.getStartAt(), result.getEndAt(), result.getSelectedCaregiverId());
    }
}
