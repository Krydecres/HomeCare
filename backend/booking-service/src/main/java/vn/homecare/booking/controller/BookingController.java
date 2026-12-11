package vn.homecare.booking.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.booking.dto.request.BookingSearchRequest;
import vn.homecare.booking.dto.request.CreateBookingRequest;
import vn.homecare.booking.dto.response.BookingDetailResponse;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.BookingSummaryResponse;
import vn.homecare.booking.service.BookingService;

/** Booking creation, listing, and detail endpoints (API-SV08-002 → 004, US-05-001, US-05-007). */
@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public BookingResponse createBooking(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateBookingRequest request) {
        return bookingService.createBooking(jwt, request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public Page<BookingSummaryResponse> searchBookings(
            @AuthenticationPrincipal Jwt jwt, @Valid BookingSearchRequest request) {
        return bookingService.searchBookings(jwt, request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public BookingDetailResponse getBookingDetail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return bookingService.getBookingDetail(jwt, id);
    }
}
