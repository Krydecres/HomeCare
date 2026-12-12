package vn.homecare.report.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.report.entity.MetricCode;
import vn.homecare.report.entity.TimeSlot;
import vn.homecare.report.repository.CaregiverPerformanceRepository;
import vn.homecare.report.repository.DailyMetricRepository;
import vn.homecare.report.repository.StaffingGapRepository;
import vn.homecare.report.service.ReportProjectionService;

/**
 * Event → read model (US-13-001, US-13-002, US-13-005). Tolerant reader: only the payload fields below are read and every
 * one is optional, so producers may add fields freely. Fields expected from other packages (R-37, documented in
 * docs/contracts/C1_EVENT_FIELDS.md):
 *
 * <ul>
 *   <li>booking.created: wardCode, careServiceId, startTime (ISO instant), shiftCount
 *   <li>booking.confirmed / booking.cancelled: wardCode, careServiceId, caregiverId, cancelledBy
 *   <li>shift.completed: wardCode, careServiceId, caregiverId, completedAt
 *   <li>dispatch.no-match: wardCode, careServiceId, startTime, waitlisted
 *   <li>payment.succeeded / payment.refunded: amount (VND, long), wardCode
 *   <li>incident.sos-raised: wardCode; incident.closed: caregiverId
 *   <li>care.no-show-detected: caregiverId
 *   <li>caregiver.verified: caregiverId, wardCode, level; caregiver.suspended: caregiverId
 *   <li>review.submitted: targetType (CAREGIVER), targetId, rating
 *   <li>account.registered: –
 * </ul>
 */
@Service
public class ReportProjectionServiceImpl implements ReportProjectionService {

    static final String UNKNOWN_WARD = "UNKNOWN";
    static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    private final DailyMetricRepository metrics;
    private final StaffingGapRepository gaps;
    private final CaregiverPerformanceRepository performances;

    public ReportProjectionServiceImpl(
            DailyMetricRepository metrics, StaffingGapRepository gaps, CaregiverPerformanceRepository performances) {
        this.metrics = metrics;
        this.gaps = gaps;
        this.performances = performances;
    }

    @Override
    @Transactional
    public void apply(EventEnvelope<JsonNode> event) {
        JsonNode p = event.payload();
        LocalDate day = event.occurredAt().atZone(VIETNAM).toLocalDate();
        String ward = ward(p);
        UUID service = uuid(p, "careServiceId");
        switch (event.eventType()) {
            case "booking.created" -> {
                count(day, ward, service, MetricCode.BOOKINGS_CREATED, 1);
                ZonedDateTime start =
                        instant(p, "startTime", event.occurredAt()).atZone(VIETNAM);
                int shifts = Math.max(1, p.path("shiftCount").asInt(1));
                gap(start, ward, service, shifts, 0, 0);
            }
            case "booking.confirmed" -> count(day, ward, service, MetricCode.BOOKINGS_CONFIRMED, 1);
            case "booking.cancelled" -> {
                count(day, ward, service, MetricCode.BOOKINGS_CANCELLED, 1);
                UUID caregiver = uuid(p, "caregiverId");
                if (caregiver != null && "CAREGIVER".equals(text(p, "cancelledBy"))) {
                    performances.increment(caregiver, 0, 1, 0, 0, 0, 0, null);
                }
            }
            case "shift.completed" -> {
                count(day, ward, service, MetricCode.SHIFTS_COMPLETED, 1);
                UUID caregiver = uuid(p, "caregiverId");
                if (caregiver != null) {
                    performances.increment(caregiver, 1, 0, 0, 0, 0, 0, instant(p, "completedAt", event.occurredAt()));
                }
            }
            case "dispatch.no-match" -> {
                count(day, ward, service, MetricCode.SHIFTS_UNFILLED, 1);
                ZonedDateTime start =
                        instant(p, "startTime", event.occurredAt()).atZone(VIETNAM);
                gap(start, ward, service, 0, 1, p.path("waitlisted").asBoolean(false) ? 1 : 0);
            }
            case "payment.succeeded" -> count(day, ward, service, MetricCode.REVENUE_VND, amount(p));
            case "payment.refunded" -> count(day, ward, service, MetricCode.REFUNDS_VND, amount(p));
            case "incident.sos-raised" -> count(day, ward, service, MetricCode.SOS_RAISED, 1);
            case "incident.closed" -> {
                UUID caregiver = uuid(p, "caregiverId");
                if (caregiver != null) {
                    performances.increment(caregiver, 0, 0, 0, 0, 0, 1, null);
                }
            }
            case "care.no-show-detected" -> {
                UUID caregiver = uuid(p, "caregiverId");
                if (caregiver != null) {
                    performances.increment(caregiver, 0, 0, 1, 0, 0, 0, null);
                }
            }
            case "caregiver.verified" -> {
                UUID caregiver = uuid(p, "caregiverId");
                if (caregiver != null) {
                    performances.upsertProfile(caregiver, text(p, "wardCode"), text(p, "level"), true);
                    count(day, ward, null, MetricCode.ACTIVE_CAREGIVERS_DELTA, 1);
                }
            }
            case "caregiver.suspended" -> {
                UUID caregiver = uuid(p, "caregiverId");
                if (caregiver != null) {
                    performances.upsertProfile(caregiver, null, null, false);
                    count(day, ward, null, MetricCode.ACTIVE_CAREGIVERS_DELTA, -1);
                }
            }
            case "review.submitted" -> {
                count(day, ward, null, MetricCode.REVIEWS_SUBMITTED, 1);
                UUID target = uuid(p, "targetId");
                int rating = p.path("rating").asInt(0);
                if (target != null && "CAREGIVER".equals(text(p, "targetType")) && rating >= 1 && rating <= 5) {
                    performances.increment(target, 0, 0, 0, rating, 1, 0, null);
                }
            }
            case "account.registered" -> count(day, UNKNOWN_WARD, null, MetricCode.ACCOUNTS_REGISTERED, 1);
            default -> {
                // Not used by any report.
            }
        }
    }

    private void count(LocalDate day, String ward, UUID service, MetricCode code, long delta) {
        if (delta != 0) {
            metrics.increment(UuidV7.next(Instant.now()), day, ward, service, code.name(), BigDecimal.valueOf(delta));
        }
    }

    private void gap(ZonedDateTime start, String ward, UUID service, int requested, int unfilled, int waiting) {
        gaps.increment(
                UuidV7.next(Instant.now()),
                start.toLocalDate(),
                ward,
                service,
                TimeSlot.of(start.toLocalTime()).name(),
                requested,
                unfilled,
                waiting);
    }

    static String ward(JsonNode p) {
        String ward = text(p, "wardCode");
        return ward == null || ward.isBlank() || ward.length() > 10 ? UNKNOWN_WARD : ward;
    }

    private static long amount(JsonNode p) {
        JsonNode amount = p.get("amount");
        return amount == null || !amount.canConvertToLong() ? 0 : Math.max(0, amount.asLong());
    }

    private static String text(JsonNode p, String field) {
        JsonNode value = p.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }

    private static UUID uuid(JsonNode p, String field) {
        String value = text(p, field);
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Instant instant(JsonNode p, String field, Instant fallback) {
        String value = text(p, field);
        try {
            return value == null ? fallback : Instant.parse(value);
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
