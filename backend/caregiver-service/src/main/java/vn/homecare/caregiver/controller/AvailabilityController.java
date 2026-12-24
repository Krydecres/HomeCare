package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.CreateAvailabilityExceptionRequest;
import vn.homecare.caregiver.dto.request.CreateLeaveRequest;
import vn.homecare.caregiver.dto.request.EligibleServicesRequest;
import vn.homecare.caregiver.dto.request.UpdateUrgentAvailabilityRequest;
import vn.homecare.caregiver.dto.request.UpdateWeeklyAvailabilityRequest;
import vn.homecare.caregiver.dto.request.UpdateWorkAreaRequest;
import vn.homecare.caregiver.dto.response.AvailabilityExceptionResponse;
import vn.homecare.caregiver.dto.response.AvailabilityResponse;
import vn.homecare.caregiver.dto.response.EligibleServicesResponse;
import vn.homecare.caregiver.dto.response.LeaveRequestResponse;
import vn.homecare.caregiver.dto.response.UrgentAvailabilityResponse;
import vn.homecare.caregiver.dto.response.WorkAreaResponse;
import vn.homecare.caregiver.service.AvailabilityService;

/** Caregiver availability and working area (API-SV06-028..032). */
@RestController
@RequestMapping("/api/v1/caregivers/me")
public class AvailabilityController {
    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @PutMapping("/availability")
    @PreAuthorize("hasRole('CAREGIVER')")
    public AvailabilityResponse updateWeekly(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateWeeklyAvailabilityRequest request) {
        return availabilityService.updateWeekly(accountId(jwt), request);
    }

    @org.springframework.web.bind.annotation.GetMapping("/availability")
    @PreAuthorize("hasRole('CAREGIVER')")
    public AvailabilityResponse getWeekly(@AuthenticationPrincipal Jwt jwt) {
        return availabilityService.getWeekly(accountId(jwt));
    }

    @PostMapping("/availability-exceptions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CAREGIVER')")
    public AvailabilityExceptionResponse createException(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateAvailabilityExceptionRequest request) {
        return availabilityService.createException(accountId(jwt), request);
    }

    @GetMapping("/availability-exceptions")
    @PreAuthorize("hasRole('CAREGIVER')")
    public java.util.List<AvailabilityExceptionResponse> getExceptions(@AuthenticationPrincipal Jwt jwt) {
        return availabilityService.getExceptions(accountId(jwt));
    }

    @PostMapping("/leave-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CAREGIVER')")
    public LeaveRequestResponse requestLeave(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateLeaveRequest request) {
        return availabilityService.requestLeave(accountId(jwt), jwt.getTokenValue(), request);
    }

    @PutMapping("/work-area")
    @PreAuthorize("hasRole('CAREGIVER')")
    public WorkAreaResponse updateWorkArea(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateWorkAreaRequest request) {
        return availabilityService.updateWorkArea(accountId(jwt), request);
    }

    @org.springframework.web.bind.annotation.GetMapping("/work-area")
    @PreAuthorize("hasRole('CAREGIVER')")
    public WorkAreaResponse getWorkArea(@AuthenticationPrincipal Jwt jwt) {
        return availabilityService.getWorkArea(accountId(jwt));
    }

    @PostMapping("/work-area/eligible-services")
    @PreAuthorize("hasRole('CAREGIVER')")
    public EligibleServicesResponse eligibleServices(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody EligibleServicesRequest request) {
        return new EligibleServicesResponse(
                availabilityService.eligibleServiceIds(accountId(jwt), request.serviceIds()));
    }

    @PutMapping("/urgent-availability")
    @PreAuthorize("hasRole('CAREGIVER')")
    public UrgentAvailabilityResponse updateUrgent(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateUrgentAvailabilityRequest request) {
        return availabilityService.updateUrgent(accountId(jwt), request);
    }

    @PostMapping("/urgent-availability/heartbeat")
    @PreAuthorize("hasRole('CAREGIVER')")
    public UrgentAvailabilityResponse heartbeatUrgent(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateUrgentAvailabilityRequest request) {
        return availabilityService.heartbeatUrgent(accountId(jwt), request);
    }

    private static java.util.UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return java.util.UUID.fromString(id == null ? jwt.getSubject() : id);
    }
}
