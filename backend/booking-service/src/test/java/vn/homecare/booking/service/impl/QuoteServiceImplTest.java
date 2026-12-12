package vn.homecare.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.booking.client.CareContextView;
import vn.homecare.booking.client.PolicyVersionView;
import vn.homecare.booking.client.PriceQuoteView;
import vn.homecare.booking.client.ServiceRequirementView;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.dto.request.CreateQuoteRequest;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.mapper.QuoteMapper;
import vn.homecare.booking.mapper.QuoteMapperImpl;
import vn.homecare.booking.repository.QuoteRepository;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.common.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
class QuoteServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-11T08:00:00Z");

    @Mock
    QuoteRepository quoteRepository;

    @Mock
    BookingContextService bookingContextService;

    QuoteServiceImpl service;

    UUID customerId;
    UUID recipientId;
    UUID serviceId;
    Jwt jwt;

    @BeforeEach
    void setUp() {
        QuoteMapper mapper = new QuoteMapperImpl();
        BookingProperties props = new BookingProperties(null, null, null, 30, 4, 60, 12);
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new QuoteServiceImpl(
                quoteRepository,
                bookingContextService,
                new ShiftPlanningServiceImpl(props, fixedClock),
                mapper,
                props,
                JsonMapper.builder().build(),
                fixedClock);
        customerId = UUID.randomUUID();
        recipientId = UUID.randomUUID();
        serviceId = UUID.randomUUID();
        jwt = Jwt.withTokenValue("tok")
                .header("alg", "none")
                .subject("kc-sub")
                .claim("accountId", customerId.toString())
                .claim("roles", List.of("CUSTOMER"))
                .build();
    }

    @Test
    @DisplayName("TC-US-05-002-1: tính báo giá chi tiết 15 phút từ catalog-service")
    void createQuoteHappyPath() {
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Instant end = start.plus(4, ChronoUnit.HOURS);
        CareContextView ctx = sampleContext("HOME", true, true);
        ServiceRequirementView req = new ServiceRequirementView(
                serviceId, "ELDERLY_CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of());
        PriceQuoteView price = new PriceQuoteView(
                serviceId, "HOUR", 4, 1, 120_000L, 480_000L, 0L, List.of(), 0L, 10_000L, 490_000L, 2);
        PolicyVersionView policy = new PolicyVersionView(
                UUID.randomUUID(),
                2,
                Map.of("gt24hRefundPct", 100),
                Map.of("C1", 2500),
                500,
                10_000L,
                50_000L,
                24,
                Map.of(),
                NOW,
                "ACTIVE",
                "admin",
                null,
                NOW);

        when(bookingContextService.requireAccessibleCareContext(jwt, recipientId))
                .thenReturn(ctx);
        when(bookingContextService.requireServiceRequirements(serviceId)).thenReturn(req);
        when(bookingContextService.calculatePriceQuote(any())).thenReturn(price);
        when(bookingContextService.getActivePolicy()).thenReturn(policy);
        when(quoteRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        QuoteResponse res = service.createQuote(
                jwt, new CreateQuoteRequest(recipientId, serviceId, "ONE_TIME", start, end, "HOUR", null, null, null));

        assertThat(res.totalVnd()).isEqualTo(490_000L);
        assertThat(res.policyVersion()).isEqualTo(2);
        assertThat(res.expiresAt()).isEqualTo(NOW.plus(15, ChronoUnit.MINUTES));
        assertThat(res.lines()).hasSize(2);
        verify(quoteRepository).save(any());
    }

    @Test
    @DisplayName("TC-US-05-001-1: đặt ca thường dưới 4 giờ → báo LEAD_TIME_TOO_SHORT")
    void rejectsShortLeadTimeForOneTime() {
        Instant start = NOW.plus(2, ChronoUnit.HOURS);
        Instant end = start.plus(2, ChronoUnit.HOURS);

        assertThatThrownBy(() -> service.createQuote(
                        jwt,
                        new CreateQuoteRequest(
                                recipientId, serviceId, "ONE_TIME", start, end, "HOUR", null, null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("LEAD_TIME_TOO_SHORT");
    }

    @Test
    @DisplayName("TC-US-05-001-2: đặt trước quá 60 ngày → BOOKING_TOO_FAR_AHEAD")
    void rejectsTooFarAhead() {
        Instant start = NOW.plus(61, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.HOURS);

        assertThatThrownBy(() -> service.createQuote(
                        jwt,
                        new CreateQuoteRequest(
                                recipientId, serviceId, "ONE_TIME", start, end, "HOUR", null, null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("BOOKING_TOO_FAR_AHEAD");
    }

    @Test
    @DisplayName("TC-US-05-001-3: thời lượng dưới tối thiểu dịch vụ → DURATION_BELOW_MINIMUM")
    void rejectsDurationBelowMinimum() {
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Instant end = start.plus(1, ChronoUnit.HOURS);
        CareContextView ctx = sampleContext("HOME", true, true);
        ServiceRequirementView req = new ServiceRequirementView(
                serviceId, "ELDERLY_CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of());

        when(bookingContextService.requireAccessibleCareContext(jwt, recipientId))
                .thenReturn(ctx);
        when(bookingContextService.requireServiceRequirements(serviceId)).thenReturn(req);

        assertThatThrownBy(() -> service.createQuote(
                        jwt,
                        new CreateQuoteRequest(
                                recipientId, serviceId, "ONE_TIME", start, end, "HOUR", null, null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("DURATION_BELOW_MINIMUM");
    }

    @Test
    @DisplayName("US-05-003: báo giá đặt lịch định kỳ T2-T4-T6 sinh nhiều ca và tính tổng tiền")
    void recurringQuotePlansMultipleShiftsAndSumsTotal() {
        Instant start = Instant.parse("2026-12-14T01:00:00Z"); // 08:00 VN Monday
        Instant end = start.plus(4, ChronoUnit.HOURS);
        CareContextView ctx = sampleContext("HOME", true, true);
        ServiceRequirementView req = new ServiceRequirementView(
                serviceId, "ELDERLY_CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of());
        PriceQuoteView singlePrice = new PriceQuoteView(
                serviceId, "HOUR", 4, 1, 120_000L, 480_000L, 0L, List.of(), 0L, 10_000L, 490_000L, 2);
        PolicyVersionView policy = samplePolicy();

        when(bookingContextService.requireAccessibleCareContext(jwt, recipientId))
                .thenReturn(ctx);
        when(bookingContextService.requireServiceRequirements(serviceId)).thenReturn(req);
        when(bookingContextService.calculatePriceQuote(any())).thenReturn(singlePrice);
        when(bookingContextService.getActivePolicy()).thenReturn(policy);

        QuoteResponse res = service.createQuote(
                jwt,
                new CreateQuoteRequest(
                        recipientId,
                        serviceId,
                        "RECURRING",
                        start,
                        end,
                        "HOUR",
                        null,
                        null,
                        null,
                        List.of("MONDAY", "WEDNESDAY", "FRIDAY"),
                        LocalDate.of(2026, 12, 20),
                        false));

        assertThat(res.shiftCount()).isEqualTo(3);
        assertThat(res.plannedShifts()).hasSize(3);
        assertThat(res.totalVnd()).isEqualTo(490_000L * 3);
    }

    @Test
    @DisplayName("US-05-004 / US-05-016: đặt dài ngày 24h hoặc trông bệnh tách ca <=12h và kèm lưu ý an toàn")
    void hospitalSitting24hSplitsInto12hShiftsWithNotice() {
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Instant end = start.plus(24, ChronoUnit.HOURS);
        CareContextView ctx = sampleContext("HOSPITAL", true, true);
        ServiceRequirementView req = new ServiceRequirementView(
                serviceId, "HOSPITAL_SITTING", "ELDERLY", false, true, "CAREGIVER", "C1", 2, 1, List.of());
        PriceQuoteView chunkPrice = new PriceQuoteView(
                serviceId, "HOUR", 12, 1, 100_000L, 1_200_000L, 0L, List.of(), 0L, 20_000L, 1_220_000L, 2);
        PolicyVersionView policy = samplePolicy();

        when(bookingContextService.requireAccessibleCareContext(jwt, recipientId))
                .thenReturn(ctx);
        when(bookingContextService.requireServiceRequirements(serviceId)).thenReturn(req);
        when(bookingContextService.calculatePriceQuote(any())).thenReturn(chunkPrice);
        when(bookingContextService.getActivePolicy()).thenReturn(policy);

        QuoteResponse res = service.createQuote(
                jwt,
                new CreateQuoteRequest(
                        recipientId,
                        serviceId,
                        "HOSPITAL_SITTING",
                        start,
                        end,
                        "HOUR",
                        null,
                        null,
                        null,
                        null,
                        null,
                        true));

        assertThat(res.shiftCount()).isEqualTo(2);
        assertThat(res.totalVnd()).isEqualTo(2_440_000L);
        assertThat(res.safetyNotice()).contains("không thay thế điều dưỡng");
    }

    @Test
    @DisplayName("US-05-005: đặt gấp trong vòng 4h kèm banner gọi 115")
    void urgentQuoteAllowsWithinFourHoursAndReturnsSafetyNotice() {
        Instant start = NOW.plus(2, ChronoUnit.HOURS);
        Instant end = start.plus(3, ChronoUnit.HOURS);
        CareContextView ctx = sampleContext("HOME", true, true);
        ServiceRequirementView req = new ServiceRequirementView(
                serviceId, "ELDERLY_CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of());
        PriceQuoteView urgentPrice = new PriceQuoteView(
                serviceId,
                "HOUR",
                3,
                1,
                120_000L,
                360_000L,
                72_000L,
                List.of(new PriceQuoteView.AppliedSurchargeView("URGENT", 2000, 72_000L)),
                0L,
                10_000L,
                442_000L,
                2);
        PolicyVersionView policy = samplePolicy();

        when(bookingContextService.requireAccessibleCareContext(jwt, recipientId))
                .thenReturn(ctx);
        when(bookingContextService.requireServiceRequirements(serviceId)).thenReturn(req);
        when(bookingContextService.calculatePriceQuote(any())).thenReturn(urgentPrice);
        when(bookingContextService.getActivePolicy()).thenReturn(policy);

        QuoteResponse res = service.createQuote(
                jwt, new CreateQuoteRequest(recipientId, serviceId, "URGENT", start, end, "HOUR", null, null, null));

        assertThat(res.bookingType()).isEqualTo("URGENT");
        assertThat(res.safetyNotice()).contains("115");
        assertThat(res.surchargeAmountVnd()).isEqualTo(72_000L);
    }

    private CareContextView sampleContext(String locationType, boolean consent, boolean hasEmergency) {
        return new CareContextView(
                recipientId,
                customerId,
                customerId,
                "Bà Lan",
                "ELDERLY",
                "ASSISTED",
                "ALERT",
                "PARTIAL",
                false,
                false,
                consent,
                false,
                null,
                List.of(),
                locationType,
                "21550",
                13.75,
                109.21,
                false,
                null,
                null,
                null,
                null,
                null,
                Map.of(),
                hasEmergency
                        ? List.of(new CareContextView.CareContextEmergencyContactView(
                                "Anh Tuấn", "0912345678", "Con", (short) 1, true))
                        : List.of());
    }

    private static PolicyVersionView samplePolicy() {
        return new PolicyVersionView(
                UUID.randomUUID(),
                2,
                Map.of("gt24hRefundPct", 100),
                Map.of("C1", 2500),
                500,
                10_000L,
                50_000L,
                24,
                Map.of(),
                NOW,
                "ACTIVE",
                "admin",
                null,
                NOW);
    }
}
