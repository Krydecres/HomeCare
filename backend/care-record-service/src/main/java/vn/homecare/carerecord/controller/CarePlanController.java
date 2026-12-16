package vn.homecare.carerecord.controller;

import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
    public ResponseEntity<CarePlanResponse> getCarePlan(@PathVariable UUID careRecipientId) {
        return ResponseEntity.ok(carePlanService.getCarePlan(careRecipientId));
    }

    @PutMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CarePlanResponse> upsertCarePlan(
            @PathVariable UUID careRecipientId, @RequestBody UpsertCarePlanRequest request) {
        return ResponseEntity.ok(carePlanService.upsertCarePlan(careRecipientId, request));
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
            @PathVariable UUID id, @RequestBody ProposeCarePlanChangeRequest request) {
        // id here is careRecipientId based on API path
        return ResponseEntity.ok(carePlanService.proposeChange(id, request));
    }
}
