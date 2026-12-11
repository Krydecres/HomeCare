package vn.homecare.booking.mapper;

import java.util.List;
import java.util.Map;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.booking.dto.response.PlannedShiftResponse;
import vn.homecare.booking.dto.response.QuoteLineItemResponse;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.entity.Quote;

@Mapper
public interface QuoteMapper {

    @Mapping(target = "quoteId", source = "quote.id")
    @Mapping(target = "careRecipientId", source = "quote.careRecipientId")
    @Mapping(target = "careServiceId", source = "quote.careServiceId")
    @Mapping(target = "bookingType", expression = "java(quote.getBookingType().name())")
    @Mapping(target = "totalVnd", source = "quote.totalVnd")
    @Mapping(target = "policyVersion", source = "quote.policyVersion")
    @Mapping(target = "expiresAt", source = "quote.expiresAt")
    QuoteResponse toResponse(
            Quote quote,
            java.time.Instant startAt,
            java.time.Instant endAt,
            String wardCode,
            long unitPriceVnd,
            long baseAmountVnd,
            long surchargeAmountVnd,
            List<QuoteLineItemResponse> lines,
            long discountAmountVnd,
            long platformFeeVnd,
            Map<String, Integer> cancelRules,
            boolean requiresMedicalOrder,
            List<PlannedShiftResponse> plannedShifts,
            int shiftCount,
            String safetyNotice);

    default QuoteResponse toResponse(
            Quote quote,
            java.time.Instant startAt,
            java.time.Instant endAt,
            String wardCode,
            long unitPriceVnd,
            long baseAmountVnd,
            long surchargeAmountVnd,
            List<QuoteLineItemResponse> lines,
            long discountAmountVnd,
            long platformFeeVnd,
            Map<String, Integer> cancelRules,
            boolean requiresMedicalOrder) {
        return toResponse(
                quote,
                startAt,
                endAt,
                wardCode,
                unitPriceVnd,
                baseAmountVnd,
                surchargeAmountVnd,
                lines,
                discountAmountVnd,
                platformFeeVnd,
                cancelRules,
                requiresMedicalOrder,
                List.of(new PlannedShiftResponse(startAt, endAt)),
                1,
                null);
    }
}
