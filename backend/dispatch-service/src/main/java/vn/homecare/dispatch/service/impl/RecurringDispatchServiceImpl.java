package vn.homecare.dispatch.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.entity.DispatchPreference;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.event.BookingConfirmedEvent;
import vn.homecare.dispatch.repository.DispatchPreferenceRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.RecurringDispatchService;

@Service
public class RecurringDispatchServiceImpl implements RecurringDispatchService {
    private final DispatchPreferenceRepository preferences;
    private final DispatchRequestRepository requests;
    private final MatchingService matchingService;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;

    public RecurringDispatchServiceImpl(
            DispatchPreferenceRepository preferences,
            DispatchRequestRepository requests,
            MatchingService matchingService,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit) {
        this.preferences = preferences;
        this.requests = requests;
        this.matchingService = matchingService;
        this.outbox = outbox;
        this.audit = audit;
    }

    @Override
    @Transactional
    public void onBookingConfirmed(BookingConfirmedEvent booking) {
        if (!"RECURRING".equals(booking.bookingType())) return;
        if (preferences.findByBookingId(booking.bookingId()).isPresent()) return;
        DispatchPreference preference = new DispatchPreference();
        preference.setBookingId(booking.bookingId());
        preference.setCustomerAccountId(booking.customerAccountId());
        preference.setAcceptBackupCaregiver(booking.acceptBackupCaregiver());
        preferences.save(preference);
    }

    @Override
    @Transactional
    public void onAssigned(UUID bookingId, UUID shiftId, UUID caregiverId) {
        DispatchPreference preference = preferences.findByBookingId(bookingId).orElse(null);
        if (preference == null) return;
        boolean firstAssignment = preference.getPrimaryCaregiverId() == null;
        if (firstAssignment) preference.setPrimaryCaregiverId(caregiverId);
        if (caregiverId.equals(preference.getBackupCaregiverId())) {
            preference.setBackupCaregiverId(null);
            preference.setBackupAccountId(null);
        }
        if (preference.isAcceptBackupCaregiver() && preference.getBackupCaregiverId() == null) {
            CandidateResponse backup;
            try {
                backup = matchingService.assessCandidates(shiftId).stream()
                        .filter(assessment -> assessment.exclusionReasons().isEmpty())
                        .map(assessment -> assessment.candidate())
                        .filter(candidate -> !candidate.caregiverId().equals(preference.getPrimaryCaregiverId()))
                        .filter(candidate -> candidate.caregiverAccountId() != null)
                        .findFirst()
                        .orElse(null);
            } catch (RuntimeException unavailable) {
                backup = null;
            }
            if (backup != null) {
                preference.setBackupCaregiverId(backup.caregiverId());
                preference.setBackupAccountId(backup.caregiverAccountId());
                outbox.record(
                        "DispatchPreference",
                        preference.getId(),
                        "dispatch.recurring-backup-proposed",
                        Map.of(
                                "bookingId",
                                bookingId,
                                "customerAccountId",
                                preference.getCustomerAccountId(),
                                "backupCaregiverId",
                                backup.caregiverId(),
                                "backupCaregiverAccountId",
                                backup.caregiverAccountId()));
            }
        }
        preferences.save(preference);
        if (firstAssignment) matchingService.activatePending(bookingId);
    }

    @Override
    @Transactional
    public void onFirstNoMatch(UUID bookingId) {
        if (preferences.findByBookingId(bookingId).isPresent()) matchingService.activatePending(bookingId);
    }

    @Override
    @Transactional
    public void leaveChain(UUID bookingId, UUID caregiverId) {
        DispatchPreference preference = preferences
                .findByBookingId(bookingId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "RECURRING_BOOKING_NOT_FOUND", "Không tìm thấy chuỗi ca định kỳ."));
        if (!caregiverId.equals(preference.getPrimaryCaregiverId())) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "NOT_PRIMARY_CAREGIVER", "Bạn không phải nhân viên chính của chuỗi ca này.");
        }
        Instant now = Instant.now();
        var future = requests.findByBookingId(bookingId).stream()
                .filter(request -> request.getStatus() != DispatchStatus.CANCELLED)
                .filter(request -> request.getStatus() != DispatchStatus.NO_MATCH)
                .filter(request -> request.getStatus() != DispatchStatus.REPLACED)
                .filter(request -> request.getStartAt().isAfter(now))
                .sorted(Comparator.comparing(request -> request.getStartAt()))
                .toList();
        if (future.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "NO_FUTURE_SHIFTS", "Chuỗi không còn ca tương lai do bạn nhận.");
        }
        if (Duration.between(now, future.getFirst().getStartAt()).compareTo(Duration.ofDays(7)) < 0) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "RECURRING_NOTICE_TOO_SHORT",
                    "Cần báo trước ít nhất 7 ngày để rời chuỗi ca.");
        }
        preference.setPrimaryCaregiverId(null);
        preferences.save(preference);
        matchingService.blockCaregiverForBooking(bookingId, caregiverId, preference.getBackupCaregiverId());
        outbox.record(
                "DispatchPreference",
                preference.getId(),
                "dispatch.recurring-primary-left",
                Map.of(
                        "bookingId",
                        bookingId,
                        "customerAccountId",
                        preference.getCustomerAccountId(),
                        "caregiverId",
                        caregiverId,
                        "affectedShiftCount",
                        future.size(),
                        "firstShiftAt",
                        future.getFirst().getStartAt()));
        audit.record("RECURRING_PRIMARY_LEFT", "DispatchPreference", preference.getId(), null);
    }
}
