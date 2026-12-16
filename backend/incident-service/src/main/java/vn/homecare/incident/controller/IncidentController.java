package vn.homecare.incident.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.homecare.incident.dto.request.RaiseSosRequest;
import vn.homecare.incident.dto.request.ReportIncidentRequest;
import vn.homecare.incident.dto.response.IncidentResponse;
import vn.homecare.incident.service.IncidentService;

/** SOS + báo sự cố (API-SV14-001, API-SV14-002). */
@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER', 'CAREGIVER', 'DISPATCHER')")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @PostMapping("/sos")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER', 'CAREGIVER')")
    public ResponseEntity<IncidentResponse> raiseSos(@RequestBody RaiseSosRequest request) {
        return ResponseEntity.ok(incidentService.raiseSos(request));
    }

    @PostMapping("/incidents")
    @PreAuthorize("hasAnyRole('CAREGIVER', 'CUSTOMER', 'DISPATCHER')")
    public ResponseEntity<IncidentResponse> reportIncident(@RequestBody ReportIncidentRequest request) {
        return ResponseEntity.ok(incidentService.reportIncident(request));
    }
}
