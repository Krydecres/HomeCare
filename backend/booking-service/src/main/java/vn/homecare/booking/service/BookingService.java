package vn.homecare.booking.service;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.BookingSearchRequest;
import vn.homecare.booking.dto.request.CreateBookingRequest;
import vn.homecare.booking.dto.request.RebookRequest;
import vn.homecare.booking.dto.response.BookingDetailResponse;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.BookingSummaryResponse;
import vn.homecare.booking.dto.response.InternalBookingResponse;
import vn.homecare.booking.dto.response.QuoteResponse;

/** Core booking lifecycle, expiration cleanup, and cross-service event handling (EP05). */
public interface BookingService {
    void handleRecurringBackupProposed(UUID bookingId, UUID backupCaregiverId, UUID backupCaregiverAccountId);

    BookingResponse createBooking(Jwt jwt, CreateBookingRequest request);

    Page<BookingSummaryResponse> searchBookings(Jwt jwt, BookingSearchRequest request);

    BookingDetailResponse getBookingDetail(Jwt jwt, UUID bookingId);

    QuoteResponse rebook(Jwt jwt, UUID bookingId, RebookRequest request);

    InternalBookingResponse getInternalBooking(UUID bookingId);

    boolean canViewCaregiverProfile(UUID bookingId, UUID accountId, UUID caregiverId);

    boolean canSelectCaregiver(UUID bookingId, UUID accountId);

    void handlePaymentSucceeded(UUID bookingId);

    void handlePaymentFailed(UUID bookingId, String reason);

    default void handleDispatchAssigned(UUID shiftId, UUID caregiverId, UUID backupCaregiverId) {
        handleDispatchAssigned(shiftId, caregiverId, caregiverId, backupCaregiverId, backupCaregiverId);
    }

    void handleDispatchAssigned(
            UUID shiftId,
            UUID caregiverId,
            UUID caregiverAccountId,
            UUID backupCaregiverId,
            UUID backupCaregiverAccountId);

    default void handleDispatchAssigned(
            UUID shiftId,
            UUID caregiverId,
            UUID caregiverAccountId,
            UUID backupCaregiverId,
            UUID backupCaregiverAccountId,
            long incentiveVnd) {
        handleDispatchAssigned(shiftId, caregiverId, caregiverAccountId, backupCaregiverId, backupCaregiverAccountId);
    }

    void handleDispatchNoMatch(UUID bookingId, UUID shiftId);

    void handleDispatchReplacementNoMatch(UUID bookingId, UUID shiftId, UUID previousCaregiverId);

    void handleDispatchReplacementNeeded(UUID shiftId, UUID previousCaregiverId, String reasonCode);

    void handleCareCheckedIn(UUID shiftId);

    void handleCareCheckedOut(UUID shiftId);

    void handleAccountDeletionRequested(UUID accountId);

    int expirePendingPayments();

    int sendUpcomingShiftReminders();
}
