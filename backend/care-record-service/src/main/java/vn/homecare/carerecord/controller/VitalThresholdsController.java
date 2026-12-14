package vn.homecare.carerecord.controller;

import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.homecare.carerecord.dto.request.UpdateVitalThresholdsRequest;
import vn.homecare.carerecord.dto.response.VitalThresholdsResponse;
import vn.homecare.carerecord.service.VitalThresholdsService;

/** Ngưỡng chỉ số sinh tồn (API-SV10-018). */
@RestController
@RequestMapping("/api/v1/care-recipients/{id}/vital-thresholds")
@PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
public class VitalThresholdsController {

    private final VitalThresholdsService thresholdsService;

    public VitalThresholdsController(VitalThresholdsService thresholdsService) {
        this.thresholdsService = thresholdsService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<VitalThresholdsResponse> getThresholds(
            @PathVariable UUID id, @RequestParam String vitalType) {
        return ResponseEntity.ok(thresholdsService.getThresholds(id, vitalType));
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<VitalThresholdsResponse> updateThresholds(
            @PathVariable UUID id, @RequestBody UpdateVitalThresholdsRequest request) {
        return ResponseEntity.ok(thresholdsService.updateThresholds(id, request));
    }
}
