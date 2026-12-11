package vn.homecare.booking.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.booking.dto.request.ShiftSearchRequest;
import vn.homecare.booking.dto.response.ShiftDetailResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.service.ShiftService;

/** Caregiver shift schedule and shift details (API-SV08-009, API-SV08-010, US-05-007, US-07-002). */
@RestController
@RequestMapping("/api/v1/shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CAREGIVER')")
    public List<ShiftSummaryResponse> listMyShifts(
            @AuthenticationPrincipal Jwt jwt, @Valid ShiftSearchRequest request) {
        return shiftService.listMyShifts(jwt, request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAREGIVER', 'CUSTOMER', 'DISPATCHER')")
    public ShiftDetailResponse getShiftDetail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return shiftService.getShiftDetail(jwt, id);
    }
}
