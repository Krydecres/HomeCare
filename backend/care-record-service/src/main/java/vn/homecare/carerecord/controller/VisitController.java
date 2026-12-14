package vn.homecare.carerecord.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;
import vn.homecare.carerecord.dto.response.LiveVisitResponse;
import vn.homecare.carerecord.dto.response.LocationPingResponse;
import vn.homecare.carerecord.service.HealthLogService;
import vn.homecare.carerecord.service.VisitService;

/** Thực hiện ca (API-SV10-004→013, API-SV10-016, API-SV10-017). */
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

    @GetMapping
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<LiveVisitResponse> getVisit(@PathVariable UUID shiftId) {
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

    @PutMapping("/{visitId}/tasks/{taskId}")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<TaskLogResponse> updateTaskLog(
            @PathVariable UUID visitId, @PathVariable UUID taskId, @RequestBody UpdateTaskLogRequest request) {
        // Override visitId from path; taskId maps to careTaskId
        UpdateTaskLogRequest adjusted =
                new UpdateTaskLogRequest(visitId, taskId, request.result(), request.reason(), request.note(), null);
        return ResponseEntity.ok(visitService.updateTaskLog(visitId, adjusted));
    }

    @PostMapping("/{visitId}/vital-signs")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VitalSignsResponse> recordVitalSigns(
            @PathVariable UUID visitId, @RequestBody RecordVitalSignsRequest request) {
        return ResponseEntity.ok(visitService.recordVitalSigns(visitId, request));
    }

    @PostMapping("/{visitId}/medications")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<MedicationLogResponse> recordMedication(
            @PathVariable UUID visitId, @RequestBody RecordMedicationRequest request) {
        return ResponseEntity.ok(visitService.recordMedication(visitId, request));
    }

    @PostMapping("/{visitId}/photos/upload-url")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<PresignedUploadResponse> createPhotoUpload(
            @PathVariable UUID visitId, @RequestBody CreatePhotoUploadRequest request) {
        return ResponseEntity.ok(visitService.createPhotoUpload(visitId, request));
    }

    @PostMapping("/{visitId}/notes")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<CareNoteResponse> createCareNote(
            @PathVariable UUID visitId, @RequestBody CreateCareNoteRequest request) {
        return ResponseEntity.ok(visitService.createCareNote(visitId, request));
    }

    @PostMapping("/{visitId}/check-out")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitReportResponse> checkOut(
            @PathVariable UUID visitId, @RequestBody CheckOutRequest request) {
        return ResponseEntity.ok(visitService.checkOutReport(visitId, request));
    }

    @PostMapping("/{visitId}/refusal")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitResponse> refuseService(
            @PathVariable UUID visitId, @RequestBody ServiceRefusalRequest request) {
        return ResponseEntity.ok(visitService.refuseService(visitId, request));
    }

    @PostMapping("/{visitId}/abuse-reports")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<AbuseReportResponse> reportAbuse(
            @PathVariable UUID visitId, @RequestBody AbuseReportRequest request) {
        return ResponseEntity.ok(visitService.reportAbuse(visitId, request));
    }

    @GetMapping("/locations")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER', 'DISPATCHER')")
    public ResponseEntity<List<LocationPingResponse>> getLocationPings(@PathVariable UUID shiftId) {
        return ResponseEntity.ok(visitService.getLocationPings(shiftId));
    }
}
