package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.booking.client.CareContextView;
import vn.homecare.booking.client.ServiceRequirementView;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.dto.request.BookingSearchRequest;
import vn.homecare.booking.dto.request.CreateBookingRequest;
import vn.homecare.booking.dto.request.CreateQuoteRequest;
import vn.homecare.booking.dto.request.RebookRequest;
import vn.homecare.booking.dto.response.BookingDetailResponse;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.BookingSummaryResponse;
import vn.homecare.booking.dto.response.BookingTimelineItemResponse;
import vn.homecare.booking.dto.response.InternalBookingResponse;
import vn.homecare.booking.dto.response.PlannedShiftResponse;
import vn.homecare.booking.dto.response.QuoteLineItemResponse;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.dto.response.ShiftPlanResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingChannel;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingStatusHistory;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.Prescription;
import vn.homecare.booking.entity.Quote;
import vn.homecare.booking.entity.RecurrenceRule;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.event.BookingCancelledEvent;
import vn.homecare.booking.event.BookingConfirmedEvent;
import vn.homecare.booking.event.BookingCreatedEvent;
import vn.homecare.booking.event.ShiftReminderDueEvent;
import vn.homecare.booking.mapper.BookingMapper;
import vn.homecare.booking.mapper.ShiftMapper;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.PrescriptionRepository;
import vn.homecare.booking.repository.QuoteRepository;
import vn.homecare.booking.repository.RecurrenceRuleRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.BookingService;
import vn.homecare.booking.service.QuoteService;
import vn.homecare.booking.service.ShiftPlanningService;
import vn.homecare.booking.service.SlotHoldService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;

@Service
public class BookingServiceImpl implements BookingService {

    private static final String AGGREGATE = "Booking";
    private static final TypeReference<List<QuoteLineItemResponse>> LINE_LIST_TYPE = new TypeReference<>() {};
    private static final Set<ShiftStatus> INACTIVE_SHIFT_STATUSES =
            EnumSet.of(ShiftStatus.CANCELLED, ShiftStatus.NO_SHOW, ShiftStatus.REPLACED);
    private static final Set<BookingStatus> ACTIVE_BOOKING_STATUSES = EnumSet.of(
            BookingStatus.PENDING_PAYMENT, BookingStatus.SEARCHING, BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS);
    private static final Set<ShiftStatus> ACTIVE_CAREGIVER_SHIFT_STATUSES =
            EnumSet.of(ShiftStatus.ASSIGNED, ShiftStatus.EN_ROUTE, ShiftStatus.CHECKED_IN);

    private final BookingRepository bookingRepository;
    private final ShiftRepository shiftRepository;
    private final QuoteRepository quoteRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final RecurrenceRuleRepository recurrenceRuleRepository;
    private final BookingContextService bookingContextService;
    private final ShiftPlanningService shiftPlanningService;
    private final QuoteService quoteService;
    private final SlotHoldService slotHoldService;
    private final BookingMapper bookingMapper;
    private final ShiftMapper shiftMapper;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final BookingProperties properties;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public BookingServiceImpl(
            BookingRepository bookingRepository,
            ShiftRepository shiftRepository,
            QuoteRepository quoteRepository,
            BookingStatusHistoryRepository historyRepository,
            PrescriptionRepository prescriptionRepository,
            RecurrenceRuleRepository recurrenceRuleRepository,
            BookingContextService bookingContextService,
            ShiftPlanningService shiftPlanningService,
            QuoteService quoteService,
            SlotHoldService slotHoldService,
            BookingMapper bookingMapper,
            ShiftMapper shiftMapper,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            BookingProperties properties,
            JsonMapper jsonMapper,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.shiftRepository = shiftRepository;
        this.quoteRepository = quoteRepository;
        this.historyRepository = historyRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.recurrenceRuleRepository = recurrenceRuleRepository;
        this.bookingContextService = bookingContextService;
        this.shiftPlanningService = shiftPlanningService;
        this.quoteService = quoteService;
        this.slotHoldService = slotHoldService;
        this.bookingMapper = bookingMapper;
        this.shiftMapper = shiftMapper;
        this.outbox = outbox;
        this.audit = audit;
        this.properties = properties;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public BookingResponse createBooking(Jwt jwt, CreateBookingRequest request) {
        Instant now = Instant.now(clock);
        if (!Boolean.TRUE.equals(request.acceptedCancellationPolicy())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "CANCELLATION_POLICY_NOT_ACCEPTED",
                    "Bạn cần xác nhận đã đọc chính sách hủy và hoàn tiền.");
        }

        UUID actorId = BookingActor.accountId(jwt);
        boolean isDispatcher = BookingActor.hasRole(jwt, "DISPATCHER");
        Quote quote = quoteRepository
                .findById(request.quoteId())
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "QUOTE_NOT_FOUND", "Không tìm thấy báo giá."));
        if (!isDispatcher && !quote.getCustomerId().equals(actorId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Báo giá không thuộc tài khoản của bạn.");
        }
        if (quote.isUsed()) {
            throw new BusinessException(HttpStatus.CONFLICT, "QUOTE_ALREADY_USED", "Báo giá này đã được sử dụng.");
        }
        if (quote.isExpired(now)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "QUOTE_EXPIRED",
                    "Báo giá đã hết hạn 15 phút, vui lòng tính lại.");
        }

        CreateQuoteRequest quoteReq = jsonMapper.readValue(quote.getRequest(), CreateQuoteRequest.class);
        QuoteResponse quoteView = jsonMapper.readValue(quote.getBreakdown(), QuoteResponse.class);

        CareContextView careContext =
                bookingContextService.requireAccessibleCareContext(jwt, quote.getCareRecipientId());
        bookingContextService.validateRecipientReadiness(careContext);
        bookingContextService.validateServiceAreaActive(careContext.wardCode());
        ServiceRequirementView requirements =
                bookingContextService.requireServiceRequirements(quote.getCareServiceId());
        bookingContextService.validateLocationCompatibility(
                careContext, requirements, quote.getBookingType().name());

        if (requirements.requiresPrescription()
                && (request.prescriptionFileKey() == null
                        || request.prescriptionFileKey().isBlank())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "PRESCRIPTION_REQUIRED",
                    "Dịch vụ y tế này bắt buộc tải lên y lệnh / đơn thuốc.");
        }

        ShiftPlanResponse plan = shiftPlanningService.planShifts(
                quote.getBookingType(),
                quoteReq.startAt(),
                quoteReq.endAt(),
                quoteReq.recurrenceDays(),
                quoteReq.untilDate());
        List<PlannedShiftResponse> plannedSlots =
                (quoteView.plannedShifts() != null && !quoteView.plannedShifts().isEmpty())
                        ? quoteView.plannedShifts()
                        : plan.shifts();

        UUID excludeServiceId =
                Boolean.TRUE.equals(request.allowConcurrentDifferentService()) ? quote.getCareServiceId() : null;
        for (PlannedShiftResponse slot : plannedSlots) {
            if (shiftRepository.existsOverlappingRecipientShift(
                    quote.getCareRecipientId(),
                    slot.startAt(),
                    slot.endAt(),
                    INACTIVE_SHIFT_STATUSES,
                    excludeServiceId)) {
                throw new BusinessException(
                        HttpStatus.CONFLICT, "SLOT_CONFLICT", "Người được chăm sóc đã có ca khác trùng thời gian này.");
            }
        }

        UUID selectedCaregiverId =
                request.selectedCaregiverId() != null ? request.selectedCaregiverId() : quoteReq.selectedCaregiverId();
        UUID bookingId = UuidV7.next(now);
        Instant holdExpiresAt = null;
        if (selectedCaregiverId != null) {
            List<PlannedShiftResponse> acquiredHolds = new ArrayList<>();
            for (PlannedShiftResponse slot : plannedSlots) {
                Instant bufferedStart = slot.startAt().minus(properties.travelBufferMinutes(), ChronoUnit.MINUTES);
                Instant bufferedEnd = slot.endAt().plus(properties.travelBufferMinutes(), ChronoUnit.MINUTES);
                if (shiftRepository.existsCaregiverConflict(
                                selectedCaregiverId, bufferedStart, bufferedEnd, INACTIVE_SHIFT_STATUSES, now)
                        || !slotHoldService.acquireHold(selectedCaregiverId, slot.startAt(), slot.endAt(), bookingId)) {
                    for (PlannedShiftResponse held : acquiredHolds) {
                        slotHoldService.releaseHold(selectedCaregiverId, held.startAt(), held.endAt());
                    }
                    throw new BusinessException(
                            HttpStatus.CONFLICT,
                            "SLOT_CONFLICT",
                            "Nhân viên bạn chọn đang bận hoặc đang được giữ chỗ trong khung giờ này.");
                }
                acquiredHolds.add(slot);
            }
            holdExpiresAt = now.plus(properties.slotHoldTtl());
        }

        BookingChannel channel = isDispatcher ? BookingChannel.PHONE : BookingChannel.WEB;
        UUID contextCustomerId = careContext.customerAccountId() != null
                ? careContext.customerAccountId()
                : careContext.ownerCustomerId();
        UUID customerId = isDispatcher
                ? (request.customerAccountId() != null
                        ? request.customerAccountId()
                        : (contextCustomerId != null ? contextCustomerId : actorId))
                : actorId;
        Instant paymentExpiresAt = now.plus(properties.pendingPaymentTtl());
        String bookingCode = String.format("BK-%06d", bookingRepository.nextBookingCodeSequence());

        Booking booking = new Booking(
                bookingId,
                bookingCode,
                customerId,
                quote.getCareRecipientId(),
                quote.getCareServiceId(),
                BookingType.valueOf(quote.getBookingType().name()),
                quote.getPolicyVersion(),
                quote.getId(),
                jsonMapper.writeValueAsString(quoteView.lines()),
                quote.getTotalVnd(),
                quoteReq.promotionCode(),
                careContext.wardCode(),
                formatLocationSnapshot(careContext),
                request.notes(),
                channel,
                selectedCaregiverId,
                requirements.requiresPrescription(),
                paymentExpiresAt,
                actorId);
        booking.setNightRestAvailable(
                Boolean.TRUE.equals(request.nightRestAvailable()) || quoteReq.isNightRestAvailable());
        booking.setAcceptBackupCaregiver(quote.getBookingType() == BookingType.RECURRING
                && Boolean.TRUE.equals(request.acceptBackupCaregiver()));
        bookingRepository.save(booking);

        if (quote.getBookingType() == BookingType.RECURRING && plan.rrule() != null && plan.untilDate() != null) {
            recurrenceRuleRepository.save(
                    new RecurrenceRule(UuidV7.next(now), bookingId, plan.rrule(), plan.untilDate()));
        }

        List<Shift> createdShifts = new ArrayList<>();
        long perShiftBase = quote.getTotalVnd() / plannedSlots.size();
        long remainder = quote.getTotalVnd() % plannedSlots.size();
        for (int i = 0; i < plannedSlots.size(); i++) {
            PlannedShiftResponse slot = plannedSlots.get(i);
            long shiftPrice = perShiftBase + (i == plannedSlots.size() - 1 ? remainder : 0L);
            String shiftCode = String.format("SH-%06d", shiftRepository.nextShiftCodeSequence());
            Shift shift = new Shift(
                    UuidV7.next(now),
                    bookingId,
                    shiftCode,
                    slot.startAt(),
                    slot.endAt(),
                    shiftPrice,
                    holdExpiresAt,
                    actorId);
            shiftRepository.save(shift);
            createdShifts.add(shift);
        }

        if (request.prescriptionFileKey() != null
                && !request.prescriptionFileKey().isBlank()) {
            prescriptionRepository.save(new Prescription(
                    UuidV7.next(now),
                    bookingId,
                    request.prescriptionFileKey(),
                    request.prescriptionIssuedBy(),
                    request.prescriptionValidUntil()));
        }

        quote.markUsed(now);
        quoteRepository.save(quote);

        recordHistory(now, bookingId, null, null, BookingStatus.PENDING_PAYMENT.name(), actorId, "Booking created");

        outbox.record(
                AGGREGATE,
                bookingId,
                "booking.created",
                new BookingCreatedEvent(
                        bookingId,
                        bookingCode,
                        customerId,
                        booking.getCareRecipientId(),
                        booking.getCareServiceId(),
                        booking.getBookingType().name(),
                        booking.getWardCode(),
                        createdShifts.getFirst().getStartAt(),
                        createdShifts.size(),
                        booking.getTotalVnd(),
                        booking.getPolicyVersion(),
                        channel.name(),
                        paymentExpiresAt));
        audit.record("BOOKING_CREATED", AGGREGATE, bookingId, null);

        List<ShiftSummaryResponse> shiftSummaries = createdShifts.stream()
                .map(s -> shiftMapper.toSummary(s, booking))
                .toList();
        return bookingMapper.toResponse(booking, shiftSummaries, plan.rrule(), plan.untilDate(), plan.safetyNotice());
    }

    @Override
    @Transactional
    public QuoteResponse rebook(Jwt jwt, UUID bookingId, RebookRequest request) {
        Booking previous = findBooking(bookingId);
        UUID actorId = BookingActor.accountId(jwt);
        boolean isDispatcher = BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN");
        if (!isDispatcher && !previous.getCustomerId().equals(actorId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền đặt lại từ đơn này.");
        }

        Instant now = Instant.now(clock);
        BookingType targetType = previous.getBookingType() == BookingType.HOSPITAL_SITTING
                ? BookingType.HOSPITAL_SITTING
                : (request.startAt().isBefore(now.plus(properties.minLeadTimeHours(), ChronoUnit.HOURS))
                        ? BookingType.URGENT
                        : BookingType.ONE_TIME);

        UUID preferredCaregiverId = null;
        if (request.keepSameCaregiverOrDefault()) {
            List<Shift> prevShifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId);
            UUID candidate = prevShifts.stream()
                    .map(Shift::getCaregiverId)
                    .filter(java.util.Objects::nonNull)
                    .findFirst()
                    .orElse(previous.getSelectedCaregiverId());
            if (candidate != null) {
                Instant bufferedStart = request.startAt().minus(properties.travelBufferMinutes(), ChronoUnit.MINUTES);
                Instant bufferedEnd = request.endAt().plus(properties.travelBufferMinutes(), ChronoUnit.MINUTES);
                boolean busy = shiftRepository.existsCaregiverConflict(
                        candidate, bufferedStart, bufferedEnd, INACTIVE_SHIFT_STATUSES, now);
                if (!busy) {
                    preferredCaregiverId = candidate;
                }
            }
        }

        return quoteService.createQuote(
                jwt,
                new CreateQuoteRequest(
                        previous.getCareRecipientId(),
                        previous.getCareServiceId(),
                        targetType.name(),
                        request.startAt(),
                        request.endAt(),
                        "HOUR",
                        null,
                        null,
                        preferredCaregiverId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingSummaryResponse> searchBookings(Jwt jwt, BookingSearchRequest request) {
        UUID customerFilter = (BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN"))
                ? null
                : BookingActor.accountId(jwt);
        Collection<BookingStatus> statuses = resolveStatusFilter(request.tab(), request.status());
        PageRequest pageable = PageRequest.of(
                request.pageOrDefault(), request.sizeOrDefault(), Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Booking> page = bookingRepository.searchBookings(
                customerFilter, request.careRecipientId(), statuses.isEmpty(), statuses, pageable);
        List<UUID> bookingIds = page.getContent().stream().map(Booking::getId).toList();
        Map<UUID, List<Shift>> shiftsByBooking = bookingIds.isEmpty()
                ? Map.of()
                : shiftRepository.findByBookingIdInOrderByStartAtAsc(bookingIds).stream()
                        .collect(Collectors.groupingBy(Shift::getBookingId));

        return page.map(b -> {
            List<Shift> shifts = shiftsByBooking.getOrDefault(b.getId(), List.of());
            Instant firstStart = shifts.isEmpty() ? null : shifts.getFirst().getStartAt();
            Instant lastEnd = shifts.isEmpty() ? null : shifts.getLast().getEndAt();
            return new BookingSummaryResponse(
                    b.getId(),
                    b.getBookingCode(),
                    b.getCareRecipientId(),
                    b.getCareServiceId(),
                    b.getBookingType().name(),
                    b.getStatus().name(),
                    b.getTotalVnd(),
                    b.getWardCode(),
                    firstStart,
                    lastEnd,
                    shifts.size(),
                    b.getCreatedAt());
        });
    }

    @Override
    @Transactional(readOnly = true)
    public BookingDetailResponse getBookingDetail(Jwt jwt, UUID bookingId) {
        Booking booking = findBooking(bookingId);
        if (!BookingActor.hasRole(jwt, "DISPATCHER") && !BookingActor.hasRole(jwt, "ADMIN")) {
            UUID actorId = BookingActor.accountId(jwt);
            if (!booking.getCustomerId().equals(actorId)) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền xem đơn này.");
            }
        }
        List<ShiftSummaryResponse> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId).stream()
                .map(s -> shiftMapper.toSummary(s, booking))
                .toList();
        List<BookingTimelineItemResponse> timeline =
                historyRepository.findByBookingIdOrderByCreatedAtAsc(bookingId).stream()
                        .map(bookingMapper::toTimelineItem)
                        .toList();
        List<QuoteLineItemResponse> lines = jsonMapper.readValue(booking.getQuoteBreakdown(), LINE_LIST_TYPE);
        return new BookingDetailResponse(
                booking.getId(),
                booking.getBookingCode(),
                booking.getCustomerId(),
                booking.getCareRecipientId(),
                booking.getCareServiceId(),
                booking.getBookingType().name(),
                booking.getStatus().name(),
                booking.getPolicyVersion(),
                lines,
                booking.getTotalVnd(),
                booking.getPromotionCode(),
                booking.getWardCode(),
                booking.getLocationSnapshot(),
                booking.getNotes(),
                booking.getChannel().name(),
                booking.getSelectedCaregiverId(),
                booking.isRequiresMedicalOrder(),
                booking.getPaymentExpiresAt(),
                booking.getCreatedAt(),
                shifts,
                timeline);
    }

    @Override
    @Transactional(readOnly = true)
    public InternalBookingResponse getInternalBooking(UUID bookingId) {
        Booking booking = findBooking(bookingId);
        List<ShiftSummaryResponse> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId).stream()
                .map(s -> shiftMapper.toSummary(s, booking))
                .toList();
        return bookingMapper.toInternal(booking, shifts);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canViewCaregiverProfile(UUID bookingId, UUID accountId, UUID caregiverId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null || !booking.getCustomerId().equals(accountId)) {
            return false;
        }
        if (caregiverId.equals(booking.getSelectedCaregiverId())) {
            return true;
        }
        return shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId).stream()
                .filter(s -> s.getStatus() != ShiftStatus.CANCELLED)
                .anyMatch(s -> caregiverId.equals(s.getCaregiverId()) || caregiverId.equals(s.getBackupCaregiverId()));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canSelectCaregiver(UUID bookingId, UUID accountId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null || !booking.getCustomerId().equals(accountId)) {
            return false;
        }
        return booking.getStatus() != BookingStatus.CANCELLED && booking.getStatus() != BookingStatus.COMPLETED;
    }

    @Override
    @Transactional
    public void handlePaymentSucceeded(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null || booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            return;
        }
        Instant now = Instant.now(clock);
        String fromStatus = booking.getStatus().name();
        booking.transitionTo(BookingStatus.SEARCHING, null);
        bookingRepository.save(booking);

        List<Shift> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId);
        recordHistory(now, bookingId, null, fromStatus, BookingStatus.SEARCHING.name(), null, "Payment succeeded");

        List<BookingConfirmedEvent.ConfirmedShiftPayload> shiftPayloads = shifts.stream()
                .map(s -> new BookingConfirmedEvent.ConfirmedShiftPayload(
                        s.getId(), s.getShiftCode(), s.getStartAt(), s.getEndAt(), s.getPriceVnd()))
                .toList();
        Instant firstStart = shifts.isEmpty() ? null : shifts.getFirst().getStartAt();
        outbox.record(
                AGGREGATE,
                bookingId,
                "booking.confirmed",
                new BookingConfirmedEvent(
                        bookingId,
                        booking.getBookingCode(),
                        booking.getCustomerId(),
                        booking.getCareRecipientId(),
                        booking.getCareServiceId(),
                        booking.getBookingType().name(),
                        booking.getWardCode(),
                        firstStart,
                        shifts.size(),
                        booking.getSelectedCaregiverId(),
                        booking.isAcceptBackupCaregiver(),
                        shiftPayloads));
    }

    @Override
    @Transactional
    public void handlePaymentFailed(UUID bookingId, String reason) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null || booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            return;
        }
        recordHistory(
                Instant.now(clock),
                bookingId,
                null,
                booking.getStatus().name(),
                booking.getStatus().name(),
                null,
                reason == null ? "Payment failed; awaiting retry" : "Payment failed: " + reason);
    }

    @Override
    @Transactional
    public void handleDispatchAssigned(
            UUID shiftId,
            UUID caregiverId,
            UUID caregiverAccountId,
            UUID backupCaregiverId,
            UUID backupCaregiverAccountId) {
        handleDispatchAssigned(
                shiftId, caregiverId, caregiverAccountId, backupCaregiverId, backupCaregiverAccountId, 0L);
    }

    @Override
    @Transactional
    public void handleDispatchAssigned(
            UUID shiftId,
            UUID caregiverId,
            UUID caregiverAccountId,
            UUID backupCaregiverId,
            UUID backupCaregiverAccountId,
            long incentiveVnd) {
        Shift shift = shiftRepository.findById(shiftId).orElse(null);
        if (shift == null) {
            return;
        }
        Booking booking = bookingRepository.findById(shift.getBookingId()).orElse(null);
        if (booking == null) {
            return;
        }
        Instant now = Instant.now(clock);
        String prevShiftStatus = shift.getStatus().name();
        if (booking.isAcceptBackupCaregiver() && backupCaregiverId == null) {
            backupCaregiverId = shift.getBackupCaregiverId();
            backupCaregiverAccountId = shift.getBackupCaregiverAccountId();
        }
        if (caregiverId.equals(backupCaregiverId)) {
            backupCaregiverId = null;
            backupCaregiverAccountId = null;
        }
        shift.assignCaregiver(
                caregiverId, caregiverAccountId, backupCaregiverId, backupCaregiverAccountId, incentiveVnd, null);
        shiftRepository.save(shift);
        slotHoldService.releaseHold(booking.getSelectedCaregiverId(), shift.getStartAt(), shift.getEndAt());
        recordHistory(
                now,
                booking.getId(),
                shiftId,
                prevShiftStatus,
                ShiftStatus.ASSIGNED.name(),
                null,
                "Caregiver assigned");

        if (booking.getStatus() == BookingStatus.SEARCHING) {
            booking.transitionTo(BookingStatus.CONFIRMED, null);
            bookingRepository.save(booking);
            recordHistory(
                    now,
                    booking.getId(),
                    null,
                    BookingStatus.SEARCHING.name(),
                    BookingStatus.CONFIRMED.name(),
                    null,
                    "Shift assigned");
        }
    }

    @Override
    @Transactional
    public void handleRecurringBackupProposed(UUID bookingId, UUID backupCaregiverId, UUID backupCaregiverAccountId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null || booking.getBookingType() != BookingType.RECURRING || !booking.isAcceptBackupCaregiver())
            return;
        for (Shift shift : shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)) {
            if (shift.getStatus() == ShiftStatus.CANCELLED
                    || shift.getStatus() == ShiftStatus.COMPLETED
                    || backupCaregiverId.equals(shift.getCaregiverId())) continue;
            shift.proposeBackup(backupCaregiverId, backupCaregiverAccountId);
            shiftRepository.save(shift);
        }
    }

    @Override
    @Transactional
    public void handleDispatchNoMatch(UUID bookingId, UUID shiftId) {
        Instant now = Instant.now(clock);
        UUID resolvedBookingId = bookingId;
        Shift unmatchedShift = null;
        if (shiftId != null) {
            Shift shift = shiftRepository.findById(shiftId).orElse(null);
            if (shift != null) {
                if (shift.getStatus() == ShiftStatus.CANCELLED || shift.getStatus() == ShiftStatus.COMPLETED) return;
                resolvedBookingId = shift.getBookingId();
                unmatchedShift = shift;
                String from = shift.getStatus().name();
                shift.cancel("SYSTEM", "NO_MATCH", null);
                shiftRepository.save(shift);
                recordHistory(
                        now,
                        resolvedBookingId,
                        shiftId,
                        from,
                        ShiftStatus.CANCELLED.name(),
                        null,
                        "No caregiver match");
            }
        }
        if (resolvedBookingId == null) {
            return;
        }
        Booking booking = bookingRepository.findById(resolvedBookingId).orElse(null);
        if (booking == null) {
            return;
        }
        if (unmatchedShift != null) {
            outbox.record(
                    "Shift",
                    unmatchedShift.getId(),
                    "booking.no-match",
                    Map.of(
                            "bookingId", booking.getId(),
                            "shiftId", unmatchedShift.getId(),
                            "customerAccountId", booking.getCustomerId(),
                            "bookingCode", booking.getBookingCode(),
                            "shiftPriceVnd", unmatchedShift.getPriceVnd(),
                            "startTime", unmatchedShift.getStartAt()));
        }
        boolean anyActiveShift = shiftRepository.findByBookingIdOrderByStartAtAsc(resolvedBookingId).stream()
                .anyMatch(s -> !INACTIVE_SHIFT_STATUSES.contains(s.getStatus()));
        if (!anyActiveShift && booking.getStatus() == BookingStatus.SEARCHING) {
            booking.transitionTo(BookingStatus.NO_MATCH, null);
            bookingRepository.save(booking);
            recordHistory(
                    now,
                    resolvedBookingId,
                    null,
                    BookingStatus.SEARCHING.name(),
                    BookingStatus.NO_MATCH.name(),
                    null,
                    "No caregiver match");
        }
    }

    @Override
    @Transactional
    public void handleDispatchReplacementNoMatch(UUID bookingId, UUID shiftId, UUID previousCaregiverId) {
        if (shiftId == null) return;
        Shift shift = shiftRepository.findById(shiftId).orElse(null);
        if (shift == null || shift.getStatus() == ShiftStatus.CANCELLED || shift.getStatus() == ShiftStatus.COMPLETED)
            return;
        if (shift.getStatus() == ShiftStatus.ASSIGNED
                && (previousCaregiverId == null || !previousCaregiverId.equals(shift.getCaregiverId()))) return;
        Booking booking = bookingRepository.findById(shift.getBookingId()).orElse(null);
        if (booking == null) return;
        if (shift.getStatus() != ShiftStatus.REPLACED) {
            String previousStatus = shift.getStatus().name();
            shift.markReplacement("NO_ELIGIBLE_CAREGIVER");
            shiftRepository.save(shift);
            recordHistory(
                    Instant.now(clock),
                    booking.getId(),
                    shiftId,
                    previousStatus,
                    ShiftStatus.REPLACED.name(),
                    null,
                    "Replacement search exhausted");
        }
        outbox.record(
                "Shift",
                shiftId,
                "booking.replacement-unfilled",
                java.util.Map.of(
                        "shiftId",
                        shiftId,
                        "bookingId",
                        booking.getId(),
                        "customerAccountId",
                        booking.getCustomerId(),
                        "shiftPriceVnd",
                        shift.getPriceVnd()));
        boolean anyActiveShift = shiftRepository.findByBookingIdOrderByStartAtAsc(booking.getId()).stream()
                .anyMatch(s -> !INACTIVE_SHIFT_STATUSES.contains(s.getStatus()));
        if (!anyActiveShift
                && (booking.getStatus() == BookingStatus.SEARCHING || booking.getStatus() == BookingStatus.CONFIRMED)) {
            String previousBookingStatus = booking.getStatus().name();
            booking.transitionTo(BookingStatus.NO_MATCH, null);
            bookingRepository.save(booking);
            recordHistory(
                    Instant.now(clock),
                    booking.getId(),
                    null,
                    previousBookingStatus,
                    BookingStatus.NO_MATCH.name(),
                    null,
                    "Replacement search exhausted");
        }
    }

    @Override
    @Transactional
    public void handleDispatchReplacementNeeded(UUID shiftId, UUID previousCaregiverId, String reasonCode) {
        Shift shift = shiftRepository.findById(shiftId).orElse(null);
        if (shift == null
                || shift.getStatus() == ShiftStatus.REPLACED
                || shift.getStatus() == ShiftStatus.CANCELLED
                || shift.getStatus() == ShiftStatus.COMPLETED
                || previousCaregiverId == null
                || !previousCaregiverId.equals(shift.getCaregiverId())) return;
        Booking booking = bookingRepository.findById(shift.getBookingId()).orElse(null);
        if (booking == null) return;
        String previousStatus = shift.getStatus().name();
        shift.markReplacement(reasonCode);
        shiftRepository.save(shift);
        recordHistory(
                Instant.now(clock),
                booking.getId(),
                shiftId,
                previousStatus,
                ShiftStatus.REPLACED.name(),
                null,
                "Replacement requested: " + reasonCode);
        outbox.record(
                "Shift",
                shiftId,
                "shift.replacement-started",
                java.util.Map.of(
                        "shiftId",
                        shiftId,
                        "bookingId",
                        booking.getId(),
                        "customerAccountId",
                        booking.getCustomerId(),
                        "reasonCode",
                        reasonCode));
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            booking.transitionTo(BookingStatus.SEARCHING, null);
            bookingRepository.save(booking);
        }
    }

    @Override
    @Transactional
    public void handleCareCheckedIn(UUID shiftId) {
        Shift shift = shiftRepository.findById(shiftId).orElse(null);
        if (shift == null) {
            return;
        }
        Booking booking = bookingRepository.findById(shift.getBookingId()).orElse(null);
        if (booking == null) {
            return;
        }
        Instant now = Instant.now(clock);
        String prevShift = shift.getStatus().name();
        shift.updateStatus(ShiftStatus.CHECKED_IN, null);
        shiftRepository.save(shift);
        recordHistory(
                now, booking.getId(), shiftId, prevShift, ShiftStatus.CHECKED_IN.name(), null, "Caregiver checked in");

        if (booking.getStatus() == BookingStatus.CONFIRMED || booking.getStatus() == BookingStatus.SEARCHING) {
            String prevBooking = booking.getStatus().name();
            booking.transitionTo(BookingStatus.IN_PROGRESS, null);
            bookingRepository.save(booking);
            recordHistory(
                    now, booking.getId(), null, prevBooking, BookingStatus.IN_PROGRESS.name(), null, "Shift started");
        }
        UUID zero = UUID.fromString("00000000-0000-0000-0000-000000000000");
        outbox.record(
                AGGREGATE,
                shiftId,
                "shift.started",
                Map.of(
                        "shiftId",
                        shiftId,
                        "bookingId",
                        booking.getId(),
                        "careRecipientId",
                        booking.getCareRecipientId(),
                        "caregiverId",
                        shift.getCaregiverId() != null ? shift.getCaregiverId() : zero,
                        "caregiverAccountId",
                        shift.effectiveCaregiverAccountId() != null ? shift.effectiveCaregiverAccountId() : zero));
    }

    @Override
    @Transactional
    public void handleCareCheckedOut(UUID shiftId) {
        Shift shift = shiftRepository.findById(shiftId).orElse(null);
        if (shift == null) {
            return;
        }
        Booking booking = bookingRepository.findById(shift.getBookingId()).orElse(null);
        if (booking == null) {
            return;
        }
        Instant now = Instant.now(clock);
        String prevShift = shift.getStatus().name();
        shift.updateStatus(ShiftStatus.COMPLETED, null);
        shiftRepository.save(shift);
        recordHistory(now, booking.getId(), shiftId, prevShift, ShiftStatus.COMPLETED.name(), null, "Shift completed");

        UUID zero = UUID.fromString("00000000-0000-0000-0000-000000000000");
        outbox.record(
                AGGREGATE,
                shiftId,
                "shift.completed",
                Map.of(
                        "shiftId", shiftId,
                        "bookingId", booking.getId(),
                        "customerAccountId", booking.getCustomerId(),
                        "caregiverId", shift.getCaregiverId() != null ? shift.getCaregiverId() : zero,
                        "caregiverAccountId",
                                shift.effectiveCaregiverAccountId() != null
                                        ? shift.effectiveCaregiverAccountId()
                                        : zero,
                        "careServiceId", booking.getCareServiceId(),
                        "priceVnd", shift.getPriceVnd(),
                        "policyVersion", booking.getPolicyVersion(),
                        "wardCode", booking.getWardCode(),
                        "completedAt", now.toString()));

        boolean allDone = shiftRepository.findByBookingIdOrderByStartAtAsc(booking.getId()).stream()
                .allMatch(
                        s -> s.getStatus() == ShiftStatus.COMPLETED || INACTIVE_SHIFT_STATUSES.contains(s.getStatus()));
        if (allDone && booking.getStatus() != BookingStatus.COMPLETED) {
            String prevBooking = booking.getStatus().name();
            booking.transitionTo(BookingStatus.COMPLETED, null);
            bookingRepository.save(booking);
            recordHistory(
                    now,
                    booking.getId(),
                    null,
                    prevBooking,
                    BookingStatus.COMPLETED.name(),
                    null,
                    "All shifts completed");
        }
    }

    @Override
    @Transactional
    public void handleAccountDeletionRequested(UUID accountId) {
        boolean hasActiveBooking = bookingRepository.existsByCustomerIdAndStatusIn(accountId, ACTIVE_BOOKING_STATUSES);
        boolean hasActiveShift =
                shiftRepository.existsByCaregiverAccountIdAndStatusIn(accountId, ACTIVE_CAREGIVER_SHIFT_STATUSES);
        if (hasActiveBooking || hasActiveShift) {
            outbox.record(
                    AGGREGATE,
                    accountId,
                    "account.deletion-objected",
                    Map.of("accountId", accountId, "reason", "ACCOUNT_HAS_ACTIVE_BOOKING"));
        }
    }

    @Override
    @Transactional
    public int expirePendingPayments() {
        Instant now = Instant.now(clock);
        List<Booking> expired = bookingRepository.findExpiredPendingPayment(now);
        for (Booking booking : expired) {
            booking.transitionTo(BookingStatus.CANCELLED, null);
            bookingRepository.save(booking);

            List<Shift> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(booking.getId());
            List<UUID> shiftIds = new ArrayList<>();
            for (Shift shift : shifts) {
                shift.cancel("SYSTEM", "PAYMENT_TIMEOUT", null);
                shiftRepository.save(shift);
                slotHoldService.releaseHold(booking.getSelectedCaregiverId(), shift.getStartAt(), shift.getEndAt());
                shiftIds.add(shift.getId());
            }
            recordHistory(
                    now,
                    booking.getId(),
                    null,
                    BookingStatus.PENDING_PAYMENT.name(),
                    BookingStatus.CANCELLED.name(),
                    null,
                    "Expired after 15 minutes unpaid");
            Instant firstStart = shifts.isEmpty() ? null : shifts.getFirst().getStartAt();
            outbox.record(
                    AGGREGATE,
                    booking.getId(),
                    "booking.cancelled",
                    new BookingCancelledEvent(
                            booking.getId(),
                            booking.getBookingCode(),
                            booking.getCustomerId(),
                            booking.getCareRecipientId(),
                            booking.getCareServiceId(),
                            booking.getWardCode(),
                            firstStart,
                            shifts.size(),
                            "PAYMENT_TIMEOUT",
                            "SYSTEM",
                            0L,
                            0L,
                            booking.getPolicyVersion(),
                            shiftIds));
        }
        return expired.size();
    }

    @Override
    @Transactional
    public int sendUpcomingShiftReminders() {
        Instant now = Instant.now(clock);
        int sent = 0;

        for (Shift shift : shiftRepository.findShiftsNeeding24hReminder(now, now.plus(24, ChronoUnit.HOURS))) {
            Booking booking = bookingRepository.findById(shift.getBookingId()).orElse(null);
            if (booking == null) {
                continue;
            }
            shift.markReminded24h(now);
            shiftRepository.save(shift);
            outbox.record(
                    AGGREGATE,
                    shift.getId(),
                    "shift.reminder-due",
                    new ShiftReminderDueEvent(
                            shift.getId(),
                            shift.getShiftCode(),
                            booking.getId(),
                            booking.getCustomerId(),
                            shift.effectiveCaregiverAccountId(),
                            booking.getCareRecipientId(),
                            shift.getStartAt(),
                            "24H"));
            sent++;
        }

        for (Shift shift : shiftRepository.findShiftsNeeding2hReminder(now, now.plus(2, ChronoUnit.HOURS))) {
            Booking booking = bookingRepository.findById(shift.getBookingId()).orElse(null);
            if (booking == null) {
                continue;
            }
            shift.markReminded2h(now);
            shiftRepository.save(shift);
            outbox.record(
                    AGGREGATE,
                    shift.getId(),
                    "shift.reminder-due",
                    new ShiftReminderDueEvent(
                            shift.getId(),
                            shift.getShiftCode(),
                            booking.getId(),
                            booking.getCustomerId(),
                            shift.effectiveCaregiverAccountId(),
                            booking.getCareRecipientId(),
                            shift.getStartAt(),
                            "2H"));
            sent++;
        }
        return sent;
    }

    private Booking findBooking(UUID bookingId) {
        return bookingRepository
                .findById(bookingId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn đặt lịch."));
    }

    private void recordHistory(
            Instant now,
            UUID bookingId,
            UUID shiftId,
            String fromStatus,
            String toStatus,
            UUID changedBy,
            String reason) {
        historyRepository.save(new BookingStatusHistory(
                UuidV7.next(now), bookingId, shiftId, fromStatus, toStatus, changedBy, reason));
    }

    private static Collection<BookingStatus> resolveStatusFilter(String tab, String explicitStatus) {
        if (explicitStatus != null && !explicitStatus.isBlank()) {
            return List.of(BookingStatus.valueOf(explicitStatus));
        }
        if (tab == null || tab.isBlank() || "ALL".equals(tab)) {
            return List.of();
        }
        return switch (tab) {
            case "UPCOMING" ->
                List.of(
                        BookingStatus.PENDING_PAYMENT,
                        BookingStatus.SEARCHING,
                        BookingStatus.CONFIRMED,
                        BookingStatus.IN_PROGRESS);
            case "PAST" -> List.of(BookingStatus.COMPLETED, BookingStatus.NO_MATCH);
            case "CANCELLED" -> List.of(BookingStatus.CANCELLED);
            default -> List.of();
        };
    }

    private static String formatLocationSnapshot(CareContextView context) {
        if ("HOSPITAL".equalsIgnoreCase(context.locationType())) {
            return String.format(
                    "Bệnh viện %s - Khoa %s - Phòng %s - Giường %s (Phường %s)",
                    nonNullOr(context.hospitalName(), "Đối tác"),
                    nonNullOr(context.department(), "-"),
                    nonNullOr(context.room(), "-"),
                    nonNullOr(context.bed(), "-"),
                    context.wardCode());
        }
        return "Nhà riêng - Phường/Xã " + context.wardCode();
    }

    private static String nonNullOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
