package vn.homecare.carerecord.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;
import vn.homecare.carerecord.service.VisitService;

/** Các endpoint scoped theo visit (API-SV10-008, 009, 010, 011, 012, 013, 016, 017). */
@RestController
@RequestMapping("/api/v1/visits/{visitId}")
@PreAuthorize("hasRole('CAREGIVER')")
public class VisitEventController {

    private final VisitService visitService;

    public VisitEventController(VisitService visitService) {
        this.visitService = visitService;
    }

    @PutMapping("/tasks/{taskId}")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<TaskLogResponse> updateTaskLog(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID visitId,
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskLogRequest request) {
        UpdateTaskLogRequest adjusted = new UpdateTaskLogRequest(
                visitId, taskId, request.result(), request.reason(), request.note(), request.doneAt());
        return ResponseEntity.ok(visitService.updateTaskLog(jwt, visitId, adjusted));
    }

    @PostMapping("/vital-signs")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VitalSignsResponse> recordVitalSigns(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID visitId,
            @Valid @RequestBody RecordVitalSignsRequest request) {
        return ResponseEntity.ok(visitService.recordVitalSigns(jwt, visitId, request));
    }

    @PostMapping("/medications")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<MedicationLogResponse> recordMedication(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID visitId,
            @Valid @RequestBody RecordMedicationRequest request) {
        return ResponseEntity.ok(visitService.recordMedication(jwt, visitId, request));
    }

    @PostMapping("/photos/upload-url")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<PresignedUploadResponse> createPhotoUpload(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID visitId,
            @Valid @RequestBody CreatePhotoUploadRequest request) {
        return ResponseEntity.ok(visitService.createPhotoUpload(jwt, visitId, request));
    }

    @PostMapping("/notes")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<CareNoteResponse> createCareNote(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID visitId,
            @Valid @RequestBody CreateCareNoteRequest request) {
        return ResponseEntity.ok(visitService.createCareNote(jwt, visitId, request));
    }

    @PostMapping("/check-out")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitReportResponse> checkOut(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID visitId, @Valid @RequestBody CheckOutRequest request) {
        return ResponseEntity.ok(visitService.checkOutReport(jwt, visitId, request));
    }

    @PostMapping("/refusal")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitResponse> refuseService(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID visitId,
            @Valid @RequestBody ServiceRefusalRequest request) {
        return ResponseEntity.ok(visitService.refuseService(jwt, visitId, request));
    }

    @PostMapping("/abuse-reports")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<AbuseReportResponse> reportAbuse(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID visitId,
            @Valid @RequestBody AbuseReportRequest request) {
        return ResponseEntity.ok(visitService.reportAbuse(jwt, visitId, request));
    }
}
