package vn.homecare.carerecord.controller;

import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
            @PathVariable UUID visitId, @PathVariable UUID taskId, @RequestBody UpdateTaskLogRequest request) {
        UpdateTaskLogRequest adjusted = new UpdateTaskLogRequest(
                visitId, taskId, request.result(), request.reason(), request.note(), request.doneAt());
        return ResponseEntity.ok(visitService.updateTaskLog(visitId, adjusted));
    }

    @PostMapping("/vital-signs")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VitalSignsResponse> recordVitalSigns(
            @PathVariable UUID visitId, @RequestBody RecordVitalSignsRequest request) {
        return ResponseEntity.ok(visitService.recordVitalSigns(visitId, request));
    }

    @PostMapping("/medications")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<MedicationLogResponse> recordMedication(
            @PathVariable UUID visitId, @RequestBody RecordMedicationRequest request) {
        return ResponseEntity.ok(visitService.recordMedication(visitId, request));
    }

    @PostMapping("/photos/upload-url")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<PresignedUploadResponse> createPhotoUpload(
            @PathVariable UUID visitId, @RequestBody CreatePhotoUploadRequest request) {
        return ResponseEntity.ok(visitService.createPhotoUpload(visitId, request));
    }

    @PostMapping("/notes")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<CareNoteResponse> createCareNote(
            @PathVariable UUID visitId, @RequestBody CreateCareNoteRequest request) {
        return ResponseEntity.ok(visitService.createCareNote(visitId, request));
    }

    @PostMapping("/check-out")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitReportResponse> checkOut(
            @PathVariable UUID visitId, @RequestBody CheckOutRequest request) {
        return ResponseEntity.ok(visitService.checkOutReport(visitId, request));
    }

    @PostMapping("/refusal")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<VisitResponse> refuseService(
            @PathVariable UUID visitId, @RequestBody ServiceRefusalRequest request) {
        return ResponseEntity.ok(visitService.refuseService(visitId, request));
    }

    @PostMapping("/abuse-reports")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<AbuseReportResponse> reportAbuse(
            @PathVariable UUID visitId, @RequestBody AbuseReportRequest request) {
        return ResponseEntity.ok(visitService.reportAbuse(visitId, request));
    }
}
