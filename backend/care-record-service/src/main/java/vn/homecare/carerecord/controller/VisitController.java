package vn.homecare.carerecord.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;
import vn.homecare.carerecord.service.VisitService;

/** Thực hiện ca – các endpoint scoped theo shift (API-SV10-004, 005, 006, 007). */
@RestController
@RequestMapping("/api/v1/shifts/{shiftId}/visit")
@PreAuthorize("hasRole('CAREGIVER')")
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    @PostMapping("/en-route")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitResponse> enRoute(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID shiftId, @Valid @RequestBody EnRouteRequest request) {
        return ResponseEntity.ok(visitService.enRoute(jwt, shiftId, request));
    }

    @PostMapping("/locations")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<Void> locationPing(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID shiftId,
            @Valid @RequestBody LocationPingRequest request) {
        visitService.locationPing(jwt, shiftId, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/check-in")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitResponse> checkIn(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID shiftId, @Valid @RequestBody CheckInRequest request) {
        return ResponseEntity.ok(visitService.checkIn(jwt, shiftId, request));
    }

    @GetMapping("/check-in-code")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER')")
    public ResponseEntity<CheckInCodeResponse> getCheckInCode(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID shiftId) {
        return ResponseEntity.ok(visitService.getCheckInCode(jwt, shiftId));
    }

    @GetMapping("/locations")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER', 'DISPATCHER')")
    public ResponseEntity<List<LocationPingResponse>> getLocationPings(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID shiftId) {
        return ResponseEntity.ok(visitService.getLocationPings(jwt, shiftId));
    }
}
