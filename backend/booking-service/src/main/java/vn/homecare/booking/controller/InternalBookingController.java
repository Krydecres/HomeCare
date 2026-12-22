package vn.homecare.booking.controller;

import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.booking.dto.response.InternalBookingResponse;
import vn.homecare.booking.dto.response.InternalShiftResponse;
import vn.homecare.booking.service.BookingService;
import vn.homecare.booking.service.ShiftService;

/**
 * Internal booking and shift snapshots for payment-service and care-record-service (API-SV08-015, API-SV08-016).
 * Never exposed through api-gateway; requires {@code ROLE_SYSTEM}.
 */
@RestController
@RequestMapping("/internal/v1")
@PreAuthorize("hasRole('SYSTEM')")
public class InternalBookingController {

    private final BookingService bookingService;
    private final ShiftService shiftService;

    public InternalBookingController(BookingService bookingService, ShiftService shiftService) {
        this.bookingService = bookingService;
        this.shiftService = shiftService;
    }

    @GetMapping("/bookings/{id}")
    @PreAuthorize("hasRole('SYSTEM')")
    public InternalBookingResponse getBooking(@PathVariable UUID id) {
        return bookingService.getInternalBooking(id);
    }

    @GetMapping("/shifts/{id}")
    @PreAuthorize("hasRole('SYSTEM')")
    public InternalShiftResponse getShift(@PathVariable UUID id) {
        return shiftService.getInternalShift(id);
    }

    @GetMapping("/bookings/{id}/caregiver-profile-access")
    @PreAuthorize("hasRole('SYSTEM')")
    public boolean canViewCaregiverProfile(
            @PathVariable UUID id, @RequestParam UUID accountId, @RequestParam UUID caregiverId) {
        return bookingService.canViewCaregiverProfile(id, accountId, caregiverId);
    }

    @GetMapping("/bookings/{id}/caregiver-selection-access")
    @PreAuthorize("hasRole('SYSTEM')")
    public boolean canSelectCaregiver(@PathVariable UUID id, @RequestParam UUID accountId) {
        return bookingService.canSelectCaregiver(id, accountId);
    }
}
