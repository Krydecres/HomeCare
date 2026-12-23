package vn.homecare.booking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.homecare.booking.dto.response.CalendarFeedTokenResponse;
import vn.homecare.booking.dto.response.InternalBookingResponse;
import vn.homecare.booking.dto.response.InternalShiftResponse;
import vn.homecare.booking.dto.response.NoMatchOptionsResponse;
import vn.homecare.booking.service.BookingService;
import vn.homecare.booking.service.CalendarFeedService;
import vn.homecare.booking.service.CancellationService;
import vn.homecare.booking.service.NoMatchService;
import vn.homecare.booking.service.PrescriptionService;
import vn.homecare.booking.service.QuoteService;
import vn.homecare.booking.service.RescheduleService;
import vn.homecare.booking.service.ShiftService;
import vn.homecare.booking.service.WaitlistService;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;

/**
 * RBAC enforcement tests for booking-service (13_RBAC, US-15-005, R-35): every disallowed role receives 403.
 */
@WebMvcTest({
    QuoteController.class,
    BookingController.class,
    ShiftController.class,
    CalendarFeedController.class,
    WaitlistController.class,
    InternalBookingController.class
})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
class BookingSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    QuoteService quoteService;

    @MockitoBean
    BookingService bookingService;

    @MockitoBean
    ShiftService shiftService;

    @MockitoBean
    CancellationService cancellationService;

    @MockitoBean
    RescheduleService rescheduleService;

    @MockitoBean
    PrescriptionService prescriptionService;

    @MockitoBean
    CalendarFeedService calendarFeedService;

    @MockitoBean
    WaitlistService waitlistService;

    @MockitoBean
    NoMatchService noMatchService;

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, String body) {
        return builder.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static RequestPostProcessor as(String... roles) {
        return jwt().authorities(java.util.Arrays.stream(roles)
                .map(r -> (org.springframework.security.core.GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList());
    }

    @Test
    @DisplayName("TC-US-05-001-6: chưa đăng nhập gọi API booking/quote/shift → 401")
    void anonymousIsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/bookings")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/shifts/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/quotes")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-US-05-002-4: role ngoài CUSTOMER/DISPATCHER không tạo quote hoặc booking được → 403")
    void disallowedRolesCannotQuoteOrBook() throws Exception {
        String quoteBody = "{\"careRecipientId\":\"" + UUID.randomUUID() + "\",\"careServiceId\":\""
                + UUID.randomUUID() + "\",\"bookingType\":\"ONE_TIME\",\"startAt\":\"2026-12-20T08:00:00Z\","
                + "\"endAt\":\"2026-12-20T12:00:00Z\"}";
        String bookingBody = "{\"quoteId\":\"" + UUID.randomUUID() + "\",\"acceptedCancellationPolicy\":true}";

        for (String role :
                new String[] {"CAREGIVER", "CAREGIVER_PENDING", "ELDER", "ACCOUNTANT", "PARTNER_ORG", "ADMIN"}) {
            mvc.perform(json(post("/api/v1/quotes"), quoteBody).with(as(role))).andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/bookings"), bookingBody).with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/bookings").with(as(role))).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("TC-US-05-007-1: chỉ CAREGIVER xem được /api/v1/shifts/me; role khác → 403")
    void onlyCaregiverReadsOwnShiftList() throws Exception {
        when(shiftService.listMyShifts(any(), any())).thenReturn(List.of());
        mvc.perform(get("/api/v1/shifts/me").with(as("CAREGIVER"))).andExpect(status().isOk());

        for (String role :
                new String[] {"CUSTOMER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "ADMIN", "ACCOUNTANT"}) {
            mvc.perform(get("/api/v1/shifts/me").with(as(role))).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("TC-US-05-007-2: API nội bộ /internal/v1 chỉ cho ROLE_SYSTEM; user thường/ADMIN → 403")
    void internalEndpointsRequireSystemRole() throws Exception {
        UUID id = UUID.randomUUID();
        when(bookingService.getInternalBooking(id))
                .thenReturn(new InternalBookingResponse(
                        id,
                        "BK-000001",
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "ONE_TIME",
                        "PENDING_PAYMENT",
                        1,
                        100_000L,
                        "21550",
                        Instant.now(),
                        List.of()));
        when(shiftService.getInternalShift(id))
                .thenReturn(new InternalShiftResponse(
                        id,
                        UUID.randomUUID(),
                        "BK-000001",
                        "SH-000001",
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        Instant.now(),
                        Instant.now().plusSeconds(3600),
                        "SCHEDULED",
                        null,
                        null,
                        null,
                        null,
                        100_000L,
                        1,
                        "21550",
                        "Phường Quy Nhơn Nam"));

        for (String role : new String[] {"CUSTOMER", "CAREGIVER", "DISPATCHER", "ADMIN", "ACCOUNTANT"}) {
            mvc.perform(get("/internal/v1/bookings/" + id).with(as(role))).andExpect(status().isForbidden());
            mvc.perform(get("/internal/v1/shifts/" + id).with(as(role))).andExpect(status().isForbidden());
            mvc.perform(get("/internal/v1/bookings/" + id + "/caregiver-profile-access")
                            .param("accountId", id.toString())
                            .param("caregiverId", id.toString())
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/internal/v1/bookings/" + id + "/caregiver-selection-access")
                            .param("accountId", id.toString())
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }

        mvc.perform(get("/internal/v1/bookings/" + id).with(as("SYSTEM"))).andExpect(status().isOk());
        mvc.perform(get("/internal/v1/shifts/" + id).with(as("SYSTEM"))).andExpect(status().isOk());
        mvc.perform(get("/internal/v1/bookings/" + id + "/caregiver-profile-access")
                        .param("accountId", id.toString())
                        .param("caregiverId", id.toString())
                        .with(as("SYSTEM")))
                .andExpect(status().isOk());
        mvc.perform(get("/internal/v1/bookings/" + id + "/caregiver-selection-access")
                        .param("accountId", id.toString())
                        .with(as("SYSTEM")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-US-05-001-7: dữ liệu đặt lịch sai định dạng → 400 VALIDATION_FAILED")
    void invalidRequestReturnsProblemDetail() throws Exception {
        mvc.perform(json(post("/api/v1/bookings"), "{}").with(as("CUSTOMER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
    }

    @Test
    @DisplayName("Batch 2 RBAC: hủy/dời/đặt lại/y lệnh/gia hạn/hủy ca/waitlist/calendar-feeds")
    void batch2EndpointsEnforceRbacAndPublicCalendarFeed() throws Exception {
        UUID id = UUID.randomUUID();
        String cancelBody = "{\"reason\":\"Bận việc\"}";
        String rescheduleBody = "{\"newStartAt\":\"2026-12-20T08:00:00Z\",\"newEndAt\":\"2026-12-20T12:00:00Z\"}";
        String rebookBody = "{\"startAt\":\"2026-12-22T08:00:00Z\",\"endAt\":\"2026-12-22T12:00:00Z\"}";
        String extendBody = "{\"additionalMinutes\":30,\"caregiverAccepted\":true}";
        String caregiverCancelBody = "{\"reason\":\"Ốm đột xuất\",\"emergency\":false}";
        String waitlistBody = "{\"careRecipientId\":\"" + id + "\",\"careServiceId\":\"" + id
                + "\",\"desiredFrom\":\"2026-12-20T08:00:00Z\",\"desiredTo\":\"2026-12-20T12:00:00Z\"}";

        for (String role : new String[] {"CAREGIVER", "CAREGIVER_PENDING", "ELDER", "ACCOUNTANT", "ADMIN"}) {
            mvc.perform(json(post("/api/v1/bookings/" + id + "/cancellation"), cancelBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/bookings/" + id + "/reschedule"), rescheduleBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/bookings/" + id + "/rebook"), rebookBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/waitlist-entries"), waitlistBody).with(as(role)))
                    .andExpect(status().isForbidden());
        }

        for (String role : new String[] {"CUSTOMER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "ADMIN"}) {
            mvc.perform(json(post("/api/v1/shifts/" + id + "/caregiver-cancellation"), caregiverCancelBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/calendar-feeds/tokens").with(as(role))).andExpect(status().isForbidden());
            mvc.perform(delete("/api/v1/calendar-feeds/tokens").with(as(role))).andExpect(status().isForbidden());
        }

        mvc.perform(json(post("/api/v1/shifts/" + id + "/extension"), extendBody)
                        .with(as("CAREGIVER_PENDING")))
                .andExpect(status().isForbidden());

        when(calendarFeedService.renderIcsFeed("abc123")).thenReturn("BEGIN:VCALENDAR\r\nEND:VCALENDAR\r\n");
        mvc.perform(get("/api/v1/calendar-feeds/abc123.ics")).andExpect(status().isOk());

        when(calendarFeedService.createOrRotateToken(any()))
                .thenReturn(new CalendarFeedTokenResponse(id, "/api/v1/calendar-feeds/tok.ics", Instant.now(), null));
        mvc.perform(post("/api/v1/calendar-feeds/tokens").with(as("CAREGIVER"))).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("US-15-005: kiểm tra 403 đầy đủ cho y lệnh, no-match options, chọn giờ thay thế, tìm lại & waitlist")
    void prescriptionsAndNoMatchEndpointsEnforce403() throws Exception {
        UUID id = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();
        String rxBody = "{\"fileKey\":\"rx/1.pdf\",\"contentType\":\"application/pdf\","
                + "\"issuedBy\":\"BS. Trần\",\"issuedDate\":\"2026-12-10\",\"validUntil\":\"2026-12-30\"}";
        String relaxBody = "{\"relaxGenderPreference\":true,\"acceptNewCaregivers\":true}";

        for (String role : new String[] {"CAREGIVER", "CAREGIVER_PENDING", "ELDER", "ACCOUNTANT", "ADMIN"}) {
            mvc.perform(json(post("/api/v1/bookings/" + id + "/prescriptions"), rxBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/bookings/" + id + "/no-match-options").with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/bookings/" + id + "/alternative-slots/" + slotId + "/select")
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/bookings/" + id + "/relaxed-search"), relaxBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/bookings/" + id + "/waitlist").with(as(role)))
                    .andExpect(status().isForbidden());
        }

        for (String role : new String[] {"CAREGIVER_PENDING", "ELDER", "ACCOUNTANT", "PARTNER_ORG", "ADMIN"}) {
            mvc.perform(get("/api/v1/bookings/" + id + "/prescriptions").with(as(role)))
                    .andExpect(status().isForbidden());
        }

        when(noMatchService.getNoMatchOptions(any(), any()))
                .thenReturn(new NoMatchOptionsResponse(List.of(), true, "1900-636-890", "GL-QNN"));
        mvc.perform(get("/api/v1/bookings/" + id + "/no-match-options").with(as("CUSTOMER")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/bookings/" + id + "/prescriptions").with(as("CAREGIVER")))
                .andExpect(status().isOk());
    }
}
