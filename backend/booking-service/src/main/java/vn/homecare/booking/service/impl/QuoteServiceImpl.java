package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.booking.client.CareContextView;
import vn.homecare.booking.client.PolicyVersionView;
import vn.homecare.booking.client.PriceQuoteQuery;
import vn.homecare.booking.client.PriceQuoteView;
import vn.homecare.booking.client.ServiceRequirementView;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.dto.request.CreateQuoteRequest;
import vn.homecare.booking.dto.response.QuoteLineItemResponse;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.Quote;
import vn.homecare.booking.mapper.QuoteMapper;
import vn.homecare.booking.repository.QuoteRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.QuoteService;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;

/**
 * Computes and persists 15-minute price quotes using catalog-service pricing & active policies (US-05-002).
 */
@Service
public class QuoteServiceImpl implements QuoteService {

    private final QuoteRepository quoteRepository;
    private final BookingContextService bookingContextService;
    private final QuoteMapper quoteMapper;
    private final BookingProperties properties;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public QuoteServiceImpl(
            QuoteRepository quoteRepository,
            BookingContextService bookingContextService,
            QuoteMapper quoteMapper,
            BookingProperties properties,
            JsonMapper jsonMapper,
            Clock clock) {
        this.quoteRepository = quoteRepository;
        this.bookingContextService = bookingContextService;
        this.quoteMapper = quoteMapper;
        this.properties = properties;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public QuoteResponse createQuote(Jwt jwt, CreateQuoteRequest request) {
        Instant now = Instant.now(clock);
        BookingType bookingType = BookingType.valueOf(request.bookingType());
        validateTimeWindow(now, request.startAt(), request.endAt(), bookingType);

        CareContextView careContext =
                bookingContextService.requireAccessibleCareContext(jwt, request.careRecipientId());
        bookingContextService.validateRecipientReadiness(careContext);
        bookingContextService.validateServiceAreaActive(careContext.wardCode());

        ServiceRequirementView requirements = bookingContextService.requireServiceRequirements(request.careServiceId());
        bookingContextService.validateLocationCompatibility(careContext, requirements, request.bookingType());

        long durationMinutes =
                Duration.between(request.startAt(), request.endAt()).toMinutes();
        int minMinutes = Math.max(1, requirements.minDurationHours()) * 60;
        if (durationMinutes < minMinutes) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "DURATION_BELOW_MINIMUM",
                    "Thời lượng tối thiểu của dịch vụ này là " + requirements.minDurationHours() + " giờ.");
        }

        String priceUnit = request.priceUnitOrDefault();
        int quantity = computeQuantity(priceUnit, durationMinutes);
        int staffCount = Math.max(requirements.requiredStaffCount(), careContext.requiresTwoCaregivers() ? 2 : 1);
        UUID customerAccountId = BookingActor.accountId(jwt);

        PriceQuoteView priceQuote = bookingContextService.calculatePriceQuote(new PriceQuoteQuery(
                request.careServiceId(),
                priceUnit,
                quantity,
                request.caregiverLevel(),
                careContext.wardCode(),
                request.startAt(),
                staffCount,
                request.promotionCode(),
                customerAccountId));

        PolicyVersionView policy = bookingContextService.getActivePolicy();
        List<QuoteLineItemResponse> lines = buildLineItems(priceQuote);
        Instant expiresAt = now.plus(properties.quoteTtl());
        UUID quoteId = UuidV7.next(now);

        Quote quote = new Quote(
                quoteId,
                customerAccountId,
                request.careRecipientId(),
                request.careServiceId(),
                bookingType,
                policy.policyVersion(),
                jsonMapper.writeValueAsString(request),
                "{}",
                priceQuote.totalAmountVnd(),
                expiresAt);

        QuoteResponse response = quoteMapper.toResponse(
                quote,
                request.startAt(),
                request.endAt(),
                careContext.wardCode(),
                priceQuote.unitPriceVnd(),
                priceQuote.baseAmountVnd(),
                priceQuote.surchargeAmountVnd(),
                lines,
                priceQuote.discountAmountVnd(),
                priceQuote.platformFeeVnd(),
                policy.cancelRules(),
                requirements.requiresPrescription());

        quote = new Quote(
                quoteId,
                customerAccountId,
                request.careRecipientId(),
                request.careServiceId(),
                bookingType,
                policy.policyVersion(),
                jsonMapper.writeValueAsString(request),
                jsonMapper.writeValueAsString(response),
                priceQuote.totalAmountVnd(),
                expiresAt);
        quoteRepository.save(quote);
        return response;
    }

    private void validateTimeWindow(Instant now, Instant startAt, Instant endAt, BookingType bookingType) {
        if (!endAt.isAfter(startAt)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "Thời gian kết thúc phải sau thời gian bắt đầu.");
        }
        long durationMinutes = Duration.between(startAt, endAt).toMinutes();
        if (durationMinutes > properties.maxShiftHours() * 60L) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SHIFT_DURATION_EXCEEDED",
                    "Mỗi ca chăm sóc tối đa " + properties.maxShiftHours() + " giờ.");
        }
        if (!startAt.isAfter(now)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "START_TIME_IN_PAST", "Thời gian bắt đầu phải ở tương lai.");
        }
        if (bookingType == BookingType.ONE_TIME
                && startAt.isBefore(now.plus(properties.minLeadTimeHours(), ChronoUnit.HOURS))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "LEAD_TIME_TOO_SHORT",
                    "Đặt ca thường cần trước tối thiểu " + properties.minLeadTimeHours()
                            + " giờ; vui lòng chọn đặt gấp.");
        }
        if (startAt.isAfter(now.plus(properties.maxAdvanceDays(), ChronoUnit.DAYS))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "BOOKING_TOO_FAR_AHEAD",
                    "Chỉ được đặt lịch trước tối đa " + properties.maxAdvanceDays() + " ngày.");
        }
    }

    private static int computeQuantity(String priceUnit, long durationMinutes) {
        return switch (priceUnit) {
            case "SHIFT_12H", "SHIFT_24H", "DAY" -> 1;
            default -> (int) Math.ceil(durationMinutes / 60.0);
        };
    }

    private static List<QuoteLineItemResponse> buildLineItems(PriceQuoteView priceQuote) {
        List<QuoteLineItemResponse> lines = new ArrayList<>();
        lines.add(new QuoteLineItemResponse("BASE", "Giá dịch vụ cơ bản", priceQuote.baseAmountVnd(), null));
        if (priceQuote.appliedSurcharges() != null) {
            for (PriceQuoteView.AppliedSurchargeView surcharge : priceQuote.appliedSurcharges()) {
                lines.add(new QuoteLineItemResponse(
                        surcharge.surchargeType(),
                        surchargeLabel(surcharge.surchargeType()),
                        surcharge.amountVnd(),
                        surcharge.rateBps()));
            }
        }
        if (priceQuote.platformFeeVnd() > 0) {
            lines.add(new QuoteLineItemResponse(
                    "PLATFORM_FEE", "Phí tiện ích nền tảng", priceQuote.platformFeeVnd(), null));
        }
        if (priceQuote.discountAmountVnd() > 0) {
            lines.add(new QuoteLineItemResponse("DISCOUNT", "Khuyến mãi", -priceQuote.discountAmountVnd(), null));
        }
        return lines;
    }

    private static String surchargeLabel(String type) {
        return switch (type) {
            case "NIGHT" -> "Phụ phí ca đêm (22h–6h)";
            case "HOLIDAY" -> "Phụ phí ngày lễ / cuối tuần";
            case "URGENT" -> "Phụ phí đặt gấp (< 4 giờ)";
            default -> "Phụ phí " + type;
        };
    }
}
