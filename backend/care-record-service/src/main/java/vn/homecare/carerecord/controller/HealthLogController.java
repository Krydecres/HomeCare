package vn.homecare.carerecord.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import vn.homecare.carerecord.dto.request.HealthLogRequest;
import vn.homecare.carerecord.dto.response.HealthLogResponse;
import vn.homecare.carerecord.service.HealthLogService;

/** Nhật ký sức khỏe + theo dõi trực tiếp (API-SV10-014, API-SV10-015). */
@RestController
@RequestMapping("/api/v1/shifts/{shiftId}/visit/live")
@PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER', 'DISPATCHER')")
class LiveVisitController {

    private final HealthLogService healthLogService;

    public LiveVisitController(HealthLogService healthLogService) {
        this.healthLogService = healthLogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER', 'DISPATCHER')")
    public ResponseEntity<vn.homecare.carerecord.dto.response.LiveVisitResponse> getLiveVisit(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID shiftId) {
        return ResponseEntity.ok(healthLogService.getLiveVisit(jwt, shiftId));
    }
}

/** Nhật ký sức khỏe dài hạn (API-SV10-015). */
@RestController
@RequestMapping("/api/v1/care-recipients/{id}/health-log")
@PreAuthorize("hasRole('CUSTOMER')")
class HealthLogController {

    private final HealthLogService healthLogService;

    public HealthLogController(HealthLogService healthLogService) {
        this.healthLogService = healthLogService;
    }

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<HealthLogResponse> getHealthLog(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @ModelAttribute HealthLogRequest request) {
        HealthLogRequest adjusted = new HealthLogRequest(
                id, request.vitalType(), request.fromAt(), request.toAt(), request.page(), request.pageSize());
        return ResponseEntity.ok(healthLogService.getHealthLog(jwt, adjusted));
    }
}
