package vn.homecare.dispatch.controller;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
    public DispatchRequestResponse create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateDispatchRequest request) {
        if (!"booking-service".equals(jwt.getClaimAsString("azp"))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CALLER_NOT_ALLOWED", "Ứng dụng gọi không được phép.");
        }
        return matchingService.createAndMatch(request);
    }

    @GetMapping("/{shiftId}/availability-count")
    public int availabilityCount(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID shiftId,
            @RequestParam Instant startAt,
            @RequestParam Instant endAt) {
        if (!"booking-service".equals(jwt.getClaimAsString("azp"))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CALLER_NOT_ALLOWED", "Ứng dụng gọi không được phép.");
        }
        return matchingService.countAvailable(shiftId, startAt, endAt);
    }
}
