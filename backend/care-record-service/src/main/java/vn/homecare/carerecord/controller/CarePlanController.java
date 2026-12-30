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
import vn.homecare.carerecord.service.CarePlanService;

/** Kế hoạch chăm sóc (API-SV10-001, API-SV10-002, API-SV10-003). */
@RestController
@RequestMapping("/api/v1/care-recipients/{careRecipientId}/care-plan")
@PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER')")
public class CarePlanController {

    private final CarePlanService carePlanService;

    public CarePlanController(CarePlanService carePlanService) {
        this.carePlanService = carePlanService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER')")
    public ResponseEntity<CarePlanResponse> getCarePlan(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID careRecipientId,
            @RequestParam(required = false) UUID shiftId) {
        return ResponseEntity.ok(carePlanService.getCarePlan(jwt, careRecipientId, shiftId));
    }

    @PutMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CarePlanResponse> upsertCarePlan(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID careRecipientId,
            @Valid @RequestBody UpsertCarePlanRequest request) {
        return ResponseEntity.ok(carePlanService.upsertCarePlan(jwt, careRecipientId, request));
    }
}

/** Đề xuất sửa care plan (API-SV10-003). */
@RestController
@RequestMapping("/api/v1/care-plans/{id}/proposals")
@PreAuthorize("hasRole('CAREGIVER')")
class CarePlanProposalController {

    private final CarePlanService carePlanService;

    public CarePlanProposalController(CarePlanService carePlanService) {
        this.carePlanService = carePlanService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CAREGIVER')")
    public ResponseEntity<CarePlanProposalResponse> proposeChange(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ProposeCarePlanChangeRequest request) {
        // id here is careRecipientId based on API path
        return ResponseEntity.ok(carePlanService.proposeChange(jwt, id, request));
    }
}
