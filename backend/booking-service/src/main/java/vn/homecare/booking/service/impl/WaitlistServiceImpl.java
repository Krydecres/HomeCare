package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.booking.client.CareContextView;
import vn.homecare.booking.dto.request.JoinWaitlistRequest;
import vn.homecare.booking.dto.response.PlannedShiftResponse;
import vn.homecare.booking.dto.response.WaitlistEntryResponse;
import vn.homecare.booking.entity.WaitlistEntry;
import vn.homecare.booking.event.WaitlistJoinedEvent;
import vn.homecare.booking.repository.WaitlistEntryRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.WaitlistService;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;

/**
 * Registers unmet demand in the waitlist and returns 3 alternative time-slot suggestions (US-05-006, API-SV08-014).
 */
@Service
public class WaitlistServiceImpl implements WaitlistService {

    private static final List<String> DEFAULT_RELAX_SUGGESTIONS = List.of(
            "Nới yêu cầu giới tính nhân viên chăm sóc",
            "Chấp nhận nhân viên mới đã qua xác minh hồ sơ",
            "Liên hệ điều phối viên để tìm nhân viên thủ công");

    private final WaitlistEntryRepository waitlistRepository;
    private final BookingContextService bookingContextService;
    private final OutboxEventRecorder outbox;
    private final Clock clock;

    public WaitlistServiceImpl(
            WaitlistEntryRepository waitlistRepository,
            BookingContextService bookingContextService,
            OutboxEventRecorder outbox,
            Clock clock) {
        this.waitlistRepository = waitlistRepository;
        this.bookingContextService = bookingContextService;
        this.outbox = outbox;
        this.clock = clock;
    }

    @Override
    @Transactional
    public WaitlistEntryResponse joinWaitlist(Jwt jwt, JoinWaitlistRequest request) {
        if (!request.desiredTo().isAfter(request.desiredFrom())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "Thời gian kết thúc phải sau thời gian bắt đầu.");
        }
        CareContextView careContext =
                bookingContextService.requireAccessibleCareContext(jwt, request.careRecipientId());
        bookingContextService.validateServiceAreaActive(careContext.wardCode());
        bookingContextService.requireServiceRequirements(request.careServiceId());

        UUID customerId = BookingActor.accountId(jwt);
        String wardCode = request.preferredWardCode() != null
                        && !request.preferredWardCode().isBlank()
                ? request.preferredWardCode()
                : careContext.wardCode();
        boolean relaxGender = Boolean.TRUE.equals(request.relaxGenderPreference());
        boolean acceptNew = Boolean.TRUE.equals(request.acceptNewCaregiver());
        Instant now = Instant.now(clock);

        WaitlistEntry entry = waitlistRepository.save(new WaitlistEntry(
                UuidV7.next(now),
                customerId,
                request.careRecipientId(),
                request.careServiceId(),
                request.desiredFrom(),
                request.desiredTo(),
                wardCode,
                relaxGender,
                acceptNew,
                request.notes()));

        outbox.record(
                "WaitlistEntry",
                entry.getId(),
                "waitlist.joined",
                new WaitlistJoinedEvent(
                        entry.getId(),
                        customerId,
                        entry.getCareRecipientId(),
                        entry.getCareServiceId(),
                        wardCode,
                        entry.getDesiredFrom(),
                        entry.getDesiredTo(),
                        relaxGender,
                        acceptNew));

        return toResponse(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaitlistEntryResponse> listMyWaitlist(Jwt jwt) {
        UUID customerId = BookingActor.accountId(jwt);
        return waitlistRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(WaitlistServiceImpl::toResponse)
                .toList();
    }

    private static WaitlistEntryResponse toResponse(WaitlistEntry entry) {
        List<PlannedShiftResponse> suggested = List.of(
                new PlannedShiftResponse(
                        entry.getDesiredFrom().plus(2, ChronoUnit.HOURS),
                        entry.getDesiredTo().plus(2, ChronoUnit.HOURS)),
                new PlannedShiftResponse(
                        entry.getDesiredFrom().plus(4, ChronoUnit.HOURS),
                        entry.getDesiredTo().plus(4, ChronoUnit.HOURS)),
                new PlannedShiftResponse(
                        entry.getDesiredFrom().plus(1, ChronoUnit.DAYS),
                        entry.getDesiredTo().plus(1, ChronoUnit.DAYS)));
        return new WaitlistEntryResponse(
                entry.getId(),
                entry.getCustomerId(),
                entry.getCareRecipientId(),
                entry.getCareServiceId(),
                entry.getDesiredFrom(),
                entry.getDesiredTo(),
                entry.getPreferredWardCode(),
                entry.getStatus().name(),
                suggested,
                DEFAULT_RELAX_SUGGESTIONS,
                entry.getCreatedAt());
    }
}
