package vn.homecare.booking.client;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Local-dev stub for catalog-service (R-37). Active ONLY when {@code stub} profile is enabled; never in default/prod.
 */
@Component
@Profile("stub")
public class StubCatalogPricingClient implements CatalogPricingClient {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long DEFAULT_HOURLY_RATE_VND = 120_000L;
    private static final long DEFAULT_PLATFORM_FEE_VND = 10_000L;

    @Override
    public PriceQuoteView quote(PriceQuoteQuery request) {
        long unitPrice = DEFAULT_HOURLY_RATE_VND;
        int qty = Math.max(1, request.quantity());
        int staff = Math.max(1, request.staffCount());
        long baseAmount = unitPrice * qty * staff;

        int hourVn = request.startTime().atZone(VIETNAM).getHour();
        boolean night = hourVn >= 22 || hourVn < 6;
        long surchargeAmount = night ? (baseAmount * 2000L) / 10_000L : 0L;
        List<PriceQuoteView.AppliedSurchargeView> surcharges =
                night ? List.of(new PriceQuoteView.AppliedSurchargeView("NIGHT", 2000, surchargeAmount)) : List.of();

        long total = baseAmount + surchargeAmount + DEFAULT_PLATFORM_FEE_VND;
        return new PriceQuoteView(
                request.careServiceId(),
                request.priceUnit(),
                qty,
                staff,
                unitPrice,
                baseAmount,
                surchargeAmount,
                surcharges,
                0L,
                DEFAULT_PLATFORM_FEE_VND,
                total,
                1);
    }

    @Override
    public PolicyVersionView getActivePolicy(Integer version) {
        return new PolicyVersionView(
                UUID.nameUUIDFromBytes("stub-policy-v1".getBytes()),
                version == null ? 1 : version,
                Map.of("gt24hRefundPct", 100, "h4To24RefundPct", 70, "lt4hRefundPct", 50, "noShowRefundPct", 0),
                Map.of("C1", 2500, "C2", 2200, "C3", 2000, "C4", 1800, "C5", 1500),
                500,
                DEFAULT_PLATFORM_FEE_VND,
                50_000L,
                24,
                Map.of("maxShiftHours", 12),
                Instant.parse("2026-11-22T00:00:00Z"),
                "ACTIVE",
                "stub",
                "Default OQ-005 / OQ-008 stub policy",
                Instant.parse("2026-11-22T00:00:00Z"));
    }

    @Override
    public ServiceRequirementView getServiceRequirements(UUID id) {
        return new ServiceRequirementView(
                id,
                "ELDERLY_DAILY_CARE",
                "ELDERLY",
                false,
                false,
                "CAREGIVER",
                "C1",
                2,
                1,
                List.of("PERSONAL_HYGIENE"));
    }

    @Override
    public ServiceAreaView getServiceArea(String wardCode) {
        String status = "OUTSIDE".equalsIgnoreCase(wardCode) ? "COMING_SOON" : "ACTIVE";
        return new ServiceAreaView(
                UUID.nameUUIDFromBytes(("area-" + wardCode).getBytes()),
                wardCode,
                "52",
                "Gia Lai",
                "Phường Quy Nhơn Nam",
                status,
                13.7589,
                109.2185,
                5000,
                null,
                null,
                null,
                false,
                0L);
    }
}
