package vn.homecare.incident.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import vn.homecare.incident.dto.request.AddIncidentActionRequest;
import vn.homecare.incident.dto.request.CloseIncidentRequest;
import vn.homecare.incident.dto.request.IncidentSearchRequest;
import vn.homecare.incident.dto.response.IncidentActionResponse;
import vn.homecare.incident.dto.response.IncidentDetailResponse;
import vn.homecare.incident.dto.response.IncidentResponse;
import vn.homecare.incident.dto.response.IncidentSummaryResponse;
import vn.homecare.incident.service.IncidentService;

/** Bảng sự cố + chi tiết + xử lý (API-SV14-003→007). */
@RestController
@RequestMapping("/api/v1/incidents")
@PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
public class IncidentBoardController {

    private final IncidentService incidentService;

    public IncidentBoardController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<List<IncidentSummaryResponse>> search(
            @AuthenticationPrincipal Jwt jwt, IncidentSearchRequest request) {
        return ResponseEntity.ok(incidentService.searchIncidents(jwt, request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<IncidentDetailResponse> getDetail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ResponseEntity.ok(incidentService.getIncident(jwt, id));
    }

    @PostMapping("/{id}/actions")
    @PreAuthorize("hasRole('DISPATCHER')")
    public ResponseEntity<IncidentActionResponse> addAction(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AddIncidentActionRequest request) {
        return ResponseEntity.ok(incidentService.addAction(jwt, id, request));
    }

    @PostMapping("/{id}/closure")
    @PreAuthorize("hasRole('DISPATCHER')")
    public ResponseEntity<IncidentResponse> close(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody CloseIncidentRequest request) {
        return ResponseEntity.ok(incidentService.closeIncident(jwt, id, request));
    }

    @GetMapping("/{id}/report")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<vn.homecare.incident.dto.response.IncidentReportResponse> getReport(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ResponseEntity.ok(incidentService.getIncidentReport(jwt, id));
    }
}
