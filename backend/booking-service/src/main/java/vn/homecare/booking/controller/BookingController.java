package vn.homecare.booking.controller;

import jakarta.validation.Valid;
import java.util.List;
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
import vn.homecare.booking.dto.request.CancelBookingRequest;
import vn.homecare.booking.dto.request.CreateBookingRequest;
import vn.homecare.booking.dto.request.RebookRequest;
import vn.homecare.booking.dto.request.RelaxedSearchRequest;
import vn.homecare.booking.dto.request.RescheduleBookingRequest;
import vn.homecare.booking.dto.request.UploadPrescriptionRequest;
import vn.homecare.booking.dto.response.BookingDetailResponse;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.BookingSummaryResponse;
import vn.homecare.booking.dto.response.CancellationResultResponse;
import vn.homecare.booking.dto.response.NoMatchOptionsResponse;
import vn.homecare.booking.dto.response.PrescriptionResponse;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.dto.response.WaitlistEntryResponse;
import vn.homecare.booking.service.BookingService;
import vn.homecare.booking.service.CancellationService;
import vn.homecare.booking.service.NoMatchService;
import vn.homecare.booking.service.PrescriptionService;
import vn.homecare.booking.service.RescheduleService;

/** Booking creation, listing, detail, cancellation, rescheduling, rebook, prescriptions & no-match recovery (API-SV08-002..008, 021..026). */
@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final CancellationService cancellationService;
    private final RescheduleService rescheduleService;
    private final PrescriptionService prescriptionService;
    private final NoMatchService noMatchService;

    public BookingController(
            BookingService bookingService,
            CancellationService cancellationService,
            RescheduleService rescheduleService,
            PrescriptionService prescriptionService,
            NoMatchService noMatchService) {
        this.bookingService = bookingService;
        this.cancellationService = cancellationService;
        this.rescheduleService = rescheduleService;
        this.prescriptionService = prescriptionService;
        this.noMatchService = noMatchService;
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

    @PostMapping("/{id}/cancellation")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public CancellationResultResponse cancelBooking(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody CancelBookingRequest request) {
        return cancellationService.cancelBooking(jwt, id, request);
    }

    @PostMapping("/{id}/reschedule")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public BookingResponse rescheduleBooking(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody RescheduleBookingRequest request) {
        return rescheduleService.reschedule(jwt, id, request);
    }

    @PostMapping("/{id}/rebook")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public QuoteResponse rebook(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody RebookRequest request) {
        return bookingService.rebook(jwt, id, request);
    }

    @PostMapping("/{id}/prescriptions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public PrescriptionResponse uploadPrescription(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UploadPrescriptionRequest request) {
        return prescriptionService.uploadPrescription(jwt, id, request);
    }

    @GetMapping("/{id}/prescriptions")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER', 'DISPATCHER')")
    public List<PrescriptionResponse> listPrescriptions(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return prescriptionService.listPrescriptions(jwt, id);
    }

    @GetMapping("/{id}/no-match-options")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public NoMatchOptionsResponse getNoMatchOptions(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return noMatchService.getNoMatchOptions(jwt, id);
    }

    @PostMapping("/{id}/alternative-slots/{slotId}/select")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public BookingResponse selectAlternativeSlot(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID slotId) {
        return noMatchService.selectAlternativeSlot(jwt, id, slotId);
    }

    @PostMapping("/{id}/relaxed-search")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public BookingResponse triggerRelaxedSearch(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody RelaxedSearchRequest request) {
        return noMatchService.triggerRelaxedSearch(jwt, id, request);
    }

    @PostMapping("/{id}/waitlist")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public WaitlistEntryResponse joinBookingWaitlist(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return noMatchService.joinBookingWaitlist(jwt, id);
    }
}
