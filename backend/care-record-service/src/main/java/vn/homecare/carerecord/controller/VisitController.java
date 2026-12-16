package vn.homecare.carerecord.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;
import vn.homecare.carerecord.service.HealthLogService;
import vn.homecare.carerecord.service.VisitService;

/** Thực hiện ca – các endpoint scoped theo shift (API-SV10-004, 005, 006, 007, 014). */
@RestController
@RequestMapping("/api/v1/shifts/{shiftId}/visit")
@PreAuthorize("hasRole('CAREGIVER')")
public class VisitController {

    private final VisitService visitService;
    private final HealthLogService healthLogService;

    public VisitController(VisitService visitService, HealthLogService healthLogService) {
        this.visitService = visitService;
        this.healthLogService = healthLogService;
    }

    @GetMapping("/live")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER', 'CAREGIVER', 'DISPATCHER')")
    public ResponseEntity<LiveVisitResponse> getLiveVisit(@PathVariable UUID shiftId) {
        return ResponseEntity.ok(healthLogService.getLiveVisit(shiftId));
    }

    @PostMapping("/en-route")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitResponse> enRoute(@PathVariable UUID shiftId, @RequestBody EnRouteRequest request) {
        return ResponseEntity.ok(visitService.enRoute(shiftId, request));
    }

    @PostMapping("/locations")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<Void> locationPing(@PathVariable UUID shiftId, @RequestBody LocationPingRequest request) {
        visitService.locationPing(shiftId, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/check-in")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitResponse> checkIn(@PathVariable UUID shiftId, @RequestBody CheckInRequest request) {
        return ResponseEntity.ok(visitService.checkIn(shiftId, request));
    }

    @GetMapping("/check-in-code")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER')")
    public ResponseEntity<CheckInCodeResponse> getCheckInCode(@PathVariable UUID shiftId) {
        return ResponseEntity.ok(visitService.getCheckInCode(shiftId));
    }

    @GetMapping("/locations")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER', 'DISPATCHER')")
    public ResponseEntity<List<LocationPingResponse>> getLocationPings(@PathVariable UUID shiftId) {
        return ResponseEntity.ok(visitService.getLocationPings(shiftId));
    }
}
