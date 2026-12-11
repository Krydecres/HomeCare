package vn.homecare.booking.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.booking.dto.request.JoinWaitlistRequest;
import vn.homecare.booking.dto.response.WaitlistEntryResponse;
import vn.homecare.booking.service.WaitlistService;

/** Waitlist endpoints when desired time slots have no available caregivers (API-SV08-014, US-05-006). */
@RestController
@RequestMapping("/api/v1/waitlist-entries")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public WaitlistEntryResponse joinWaitlist(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody JoinWaitlistRequest request) {
        return waitlistService.joinWaitlist(jwt, request);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<WaitlistEntryResponse> listMyWaitlist(@AuthenticationPrincipal Jwt jwt) {
        return waitlistService.listMyWaitlist(jwt);
    }
}
