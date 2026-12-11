package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import vn.homecare.booking.dto.response.PlannedShiftResponse;
import vn.homecare.booking.dto.response.QuoteLineItemResponse;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.dto.response.ShiftPlanResponse;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.Quote;
import vn.homecare.booking.mapper.QuoteMapper;
import vn.homecare.booking.repository.QuoteRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.QuoteService;
import vn.homecare.booking.service.ShiftPlanningService;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;

/**
 * Computes and persists 15-minute price quotes using catalog-service pricing & active policies (US-05-002..005, 016).
 */
@Service
public class QuoteServiceImpl implements QuoteService {

    private final QuoteRepository quoteRepository;
    private final BookingContextService bookingContextService;
    private final ShiftPlanningService shiftPlanningService;
    private final QuoteMapper quoteMapper;
    private final BookingProperties properties;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public QuoteServiceImpl(
            QuoteRepository quoteRepository,
            BookingContextService bookingContextService,
            ShiftPlanningService shiftPlanningService,
            QuoteMapper quoteMapper,
            BookingProperties properties,
            JsonMapper jsonMapper,
            Clock clock) {
        this.quoteRepository = quoteRepository;
        this.bookingContextService = bookingContextService;
        this.shiftPlanningService = shiftPlanningService;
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
        ShiftPlanResponse plan = shiftPlanningService.planShifts(
                bookingType, request.startAt(), request.endAt(), request.recurrenceDays(), request.untilDate());

        CareContextView careContext =
                bookingContextService.requireAccessibleCareContext(jwt, request.careRecipientId());
        bookingContextService.validateRecipientReadiness(careContext);
        bookingContextService.validateServiceAreaActive(careContext.wardCode());

        ServiceRequirementView requirements = bookingContextService.requireServiceRequirements(request.careServiceId());
        bookingContextService.validateLocationCompatibility(careContext, requirements, request.bookingType());

        int minMinutes = Math.max(1, requirements.minDurationHours()) * 60;
        for (PlannedShiftResponse slot : plan.shifts()) {
            long durationMinutes =
                    Duration.between(slot.startAt(), slot.endAt()).toMinutes();
            if (durationMinutes < minMinutes) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "DURATION_BELOW_MINIMUM",
                        "Thời lượng tối thiểu của dịch vụ này là " + requirements.minDurationHours() + " giờ.");
            }
        }

        String priceUnit = request.priceUnitOrDefault();
        int staffCount = Math.max(requirements.requiredStaffCount(), careContext.requiresTwoCaregivers() ? 2 : 1);
        UUID customerAccountId = BookingActor.accountId(jwt);

        long unitPriceVnd = 0L;
        long totalBase = 0L;
        long totalSurcharge = 0L;
        long totalDiscount = 0L;
        long totalPlatformFee = 0L;
        long totalAmount = 0L;
        Map<String, SurchargeAccumulator> surchargeTotals = new LinkedHashMap<>();

        for (int i = 0; i < plan.shifts().size(); i++) {
            PlannedShiftResponse slot = plan.shifts().get(i);
            long durationMinutes =
                    Duration.between(slot.startAt(), slot.endAt()).toMinutes();
            int quantity = computeQuantity(priceUnit, durationMinutes);
            PriceQuoteView slotQuote = bookingContextService.calculatePriceQuote(new PriceQuoteQuery(
                    request.careServiceId(),
                    priceUnit,
                    quantity,
                    request.caregiverLevel(),
                    careContext.wardCode(),
                    slot.startAt(),
                    staffCount,
                    request.promotionCode(),
                    customerAccountId));
            if (i == 0) {
                unitPriceVnd = slotQuote.unitPriceVnd();
            }
            totalBase += slotQuote.baseAmountVnd();
            totalSurcharge += slotQuote.surchargeAmountVnd();
            totalDiscount += slotQuote.discountAmountVnd();
            totalPlatformFee += slotQuote.platformFeeVnd();
            totalAmount += slotQuote.totalAmountVnd();
            if (slotQuote.appliedSurcharges() != null) {
                for (PriceQuoteView.AppliedSurchargeView surcharge : slotQuote.appliedSurcharges()) {
                    surchargeTotals.compute(
                            surcharge.surchargeType(),
                            (k, acc) -> acc == null
                                    ? new SurchargeAccumulator(surcharge.amountVnd(), surcharge.rateBps())
                                    : new SurchargeAccumulator(
                                            acc.amountVnd() + surcharge.amountVnd(), surcharge.rateBps()));
                }
            }
        }

        PolicyVersionView policy = bookingContextService.getActivePolicy();
        List<QuoteLineItemResponse> lines = buildLineItems(totalBase, surchargeTotals, totalPlatformFee, totalDiscount);
        Instant expiresAt = now.plus(properties.quoteTtl());
        UUID quoteId = UuidV7.next(now);

        Quote draft = new Quote(
                quoteId,
                customerAccountId,
                request.careRecipientId(),
                request.careServiceId(),
                bookingType,
                policy.policyVersion(),
                jsonMapper.writeValueAsString(request),
                "{}",
                totalAmount,
                expiresAt);

        QuoteResponse response = quoteMapper.toResponse(
                draft,
                plan.shifts().getFirst().startAt(),
                plan.shifts().getLast().endAt(),
                careContext.wardCode(),
                unitPriceVnd,
                totalBase,
                totalSurcharge,
                lines,
                totalDiscount,
                totalPlatformFee,
                policy.cancelRules(),
                requirements.requiresPrescription(),
                plan.shifts(),
                plan.shifts().size(),
                plan.safetyNotice());

        Quote persisted = new Quote(
                quoteId,
                customerAccountId,
                request.careRecipientId(),
                request.careServiceId(),
                bookingType,
                policy.policyVersion(),
                jsonMapper.writeValueAsString(request),
                jsonMapper.writeValueAsString(response),
                totalAmount,
                expiresAt);
        quoteRepository.save(persisted);
        return response;
    }

    private static int computeQuantity(String priceUnit, long durationMinutes) {
        return switch (priceUnit) {
            case "SHIFT_12H", "SHIFT_24H", "DAY" -> 1;
            default -> (int) Math.ceil(durationMinutes / 60.0);
        };
    }

    private static List<QuoteLineItemResponse> buildLineItems(
            long baseAmountVnd,
            Map<String, SurchargeAccumulator> surchargeTotals,
            long platformFeeVnd,
            long discountAmountVnd) {
        List<QuoteLineItemResponse> lines = new ArrayList<>();
        lines.add(new QuoteLineItemResponse("BASE", "Giá dịch vụ cơ bản", baseAmountVnd, null));
        for (Map.Entry<String, SurchargeAccumulator> entry : surchargeTotals.entrySet()) {
            lines.add(new QuoteLineItemResponse(
                    entry.getKey(),
                    surchargeLabel(entry.getKey()),
                    entry.getValue().amountVnd(),
                    entry.getValue().rateBps()));
        }
        if (platformFeeVnd > 0) {
            lines.add(new QuoteLineItemResponse("PLATFORM_FEE", "Phí tiện ích nền tảng", platformFeeVnd, null));
        }
        if (discountAmountVnd > 0) {
            lines.add(new QuoteLineItemResponse("DISCOUNT", "Khuyến mãi", -discountAmountVnd, null));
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

    private record SurchargeAccumulator(long amountVnd, Integer rateBps) {}
}
