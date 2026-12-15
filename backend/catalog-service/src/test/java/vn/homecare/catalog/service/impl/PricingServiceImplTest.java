package vn.homecare.catalog.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.homecare.catalog.dto.request.PriceQuoteRequest;
import vn.homecare.catalog.dto.request.UpdateServicePricesRequest;
import vn.homecare.catalog.dto.request.UpdateServicePricesRequest.ServicePriceItem;
import vn.homecare.catalog.dto.response.PolicyVersionResponse;
import vn.homecare.catalog.dto.response.PriceQuoteResponse;
import vn.homecare.catalog.entity.CareService;
import vn.homecare.catalog.entity.PriceUnit;
import vn.homecare.catalog.entity.ServiceCategory;
import vn.homecare.catalog.entity.ServicePrice;
import vn.homecare.catalog.entity.Surcharge;
import vn.homecare.catalog.entity.SurchargeType;
import vn.homecare.catalog.mapper.PricingMapper;
import vn.homecare.catalog.repository.CareServiceRepository;
import vn.homecare.catalog.repository.ServicePriceRepository;
import vn.homecare.catalog.repository.SurchargeRepository;
import vn.homecare.catalog.service.PolicyService;
import vn.homecare.catalog.service.PromotionService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@ExtendWith(MockitoExtension.class)
class PricingServiceImplTest {

    @Mock
    CareServiceRepository careServiceRepository;

    @Mock
    ServicePriceRepository servicePriceRepository;

    @Mock
    SurchargeRepository surchargeRepository;

    @Mock
    PolicyService policyService;

    @Mock
    PromotionService promotionService;

    @Mock
    PricingMapper pricingMapper;

    @Mock
    OutboxEventRecorder outboxEventRecorder;

    @Mock
    AuditEventRecorder auditEventRecorder;

    PricingServiceImpl pricingService;

    private final Clock clock = Clock.fixed(Instant.parse("2026-02-17T14:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        pricingService = new PricingServiceImpl(
                careServiceRepository,
                servicePriceRepository,
                surchargeRepository,
                policyService,
                promotionService,
                pricingMapper,
                outboxEventRecorder,
                auditEventRecorder,
                clock);
    }

    @Test
    @DisplayName("TC-US-04-003-1: cập nhật bảng giá chồng thời gian hiệu lực → PRICE_OVERLAP")
    void rejectsOverlappingPriceRanges() {
        UUID serviceId = UUID.randomUUID();
        CareService service = new CareService();
        service.setCode("ELDERLY_ADL");
        service.setCategory(ServiceCategory.ELDERLY);
        when(careServiceRepository.findById(serviceId)).thenReturn(Optional.of(service));

        UpdateServicePricesRequest req = new UpdateServicePricesRequest(List.of(
                new ServicePriceItem(
                        "HOUR", "C1", "GL-QNN", 95_000L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30)),
                new ServicePriceItem("HOUR", "C1", "GL-QNN", 105_000L, LocalDate.of(2026, 6, 1), null)));

        assertThatThrownBy(() -> pricingService.updateServicePrices(serviceId, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("PRICE_OVERLAP");
    }

    @Test
    @DisplayName("TC-US-04-003-2: phụ phí cộng dồn (đêm + lễ + đặt gấp > 100%) bị trần tối đa +100% giá cơ bản")
    void capsCumulativeSurchargesAtHundredPercent() {
        UUID serviceId = UUID.randomUUID();
        CareService service = new CareService();
        service.setCode("ELDERLY_ADL");
        service.setCategory(ServiceCategory.ELDERLY);
        service.setMinLevel("C1");
        service.setRequiredStaffCount(1);
        when(careServiceRepository.findById(serviceId)).thenReturn(Optional.of(service));

        ServicePrice price = new ServicePrice();
        price.setCareServiceId(serviceId);
        price.setPriceUnit(PriceUnit.HOUR);
        price.setCaregiverLevel("C1");
        price.setWardCode("GL-QNN");
        price.setPriceVnd(100_000L);
        price.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        when(servicePriceRepository.findByCareServiceIdOrderByPriceUnitAscEffectiveFromDesc(serviceId))
                .thenReturn(List.of(price));

        Surcharge night = new Surcharge();
        night.setSurchargeType(SurchargeType.NIGHT);
        night.setRateBps(5000);
        Surcharge holiday = new Surcharge();
        holiday.setSurchargeType(SurchargeType.HOLIDAY);
        holiday.setRateBps(6000);
        holiday.setRule(Map.of("dates", List.of("2026-02-17")));
        Surcharge urgent = new Surcharge();
        urgent.setSurchargeType(SurchargeType.URGENT);
        urgent.setRateBps(3000);
        when(surchargeRepository.findByActiveTrueOrderBySurchargeTypeAsc()).thenReturn(List.of(night, holiday, urgent));

        when(policyService.getActiveOrByVersion(null))
                .thenReturn(new PolicyVersionResponse(
                        UUID.randomUUID(),
                        1,
                        Map.of(),
                        Map.of("C1", 2500),
                        500,
                        10_000L,
                        100_000L,
                        24,
                        Map.of(),
                        Instant.parse("2026-01-01T00:00:00Z"),
                        "ACTIVE",
                        "system",
                        null,
                        Instant.parse("2026-01-01T00:00:00Z")));

        // 2026-02-17T15:30:00Z = 22:30 Asia/Ho_Chi_Minh (night + holiday + urgent 90m lead)
        PriceQuoteResponse quote = pricingService.quote(new PriceQuoteRequest(
                serviceId, "HOUR", 4, "C1", "GL-QNN", Instant.parse("2026-02-17T15:30:00Z"), 1, null, null));

        assertThat(quote.baseAmountVnd()).isEqualTo(400_000L);
        // Raw surcharges = 50% + 60% + 30% = 140% (560k), capped at 100% (400k)
        assertThat(quote.surchargeAmountVnd()).isEqualTo(400_000L);
        assertThat(quote.platformFeeVnd()).isEqualTo(10_000L);
        assertThat(quote.totalAmountVnd()).isEqualTo(810_000L);
    }
}
