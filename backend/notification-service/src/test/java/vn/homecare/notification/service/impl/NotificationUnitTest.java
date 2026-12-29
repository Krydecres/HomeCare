package vn.homecare.notification.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.notification.config.NotificationMessagingConfig;
import vn.homecare.notification.dto.request.UpdateNotificationPreferencesRequest;
import vn.homecare.notification.dto.response.MaskResult;
import vn.homecare.notification.entity.DeliveryAttempt;
import vn.homecare.notification.entity.DeliveryChannel;
import vn.homecare.notification.entity.DeliveryStatus;
import vn.homecare.notification.entity.NotificationPreference;
import vn.homecare.notification.entity.NotificationType;
import vn.homecare.notification.repository.NotificationPreferenceRepository;
import vn.homecare.notification.security.WsPrincipal;
import vn.homecare.notification.security.WsTicketChannelInterceptor;
import vn.homecare.notification.service.ConversationService;
import vn.homecare.notification.service.WsTicketService;

/** Unit tests of masking, templates, preferences, retry policy and STOMP subscription rules (Mockito only). */
class NotificationUnitTest {

    @Test
    void documentRenewalEventIsSubscribed() {
        assertThat(NotificationMessagingConfig.EVENTS).contains("caregiver.license-expiring");
    }

    @Test
    void preliminaryReviewUpdatesAreSubscribed() {
        assertThat(NotificationMessagingConfig.EVENTS).contains("caregiver.verification-updated");
        assertThat(NotificationType.valueOf("PROFILE_REVIEW_UPDATE")).isNotNull();
    }

    @Test
    void replacementAndVoucherEventsAreSubscribed() {
        assertThat(NotificationMessagingConfig.EVENTS)
                .contains(
                        "shift.replacement-started",
                        "booking.replacement-unfilled",
                        "catalog.compensation-voucher-issued");
        assertThat(NotificationType.COMPENSATION_VOUCHER.mandatory()).isFalse();
        assertThat(NotificationType.REPLACEMENT_UNFILLED.critical()).isTrue();
    }

    @Test
    void noMatchNotifiesCustomerByPushAndSms() {
        assertThat(NotificationMessagingConfig.EVENTS).contains("booking.no-match");
        assertThat(NotificationType.BOOKING_NO_MATCH.critical()).isTrue();
    }

    private final MessageMaskingServiceImpl masking = new MessageMaskingServiceImpl();

    @Test
    @DisplayName("TC-US-11-003-1: che SĐT (kể cả viết cách), email, link, số tài khoản; giữ nguyên câu bình thường")
    void masksContactDetails() {
        assertThat(masking.mask("Gọi em 0912 345 678 nhé").text()).isEqualTo("Gọi em [đã ẩn] nhé");
        assertThat(masking.mask("zalo +84.912.345.678").masked()).isTrue();
        assertThat(masking.mask("mail lan@gmail.com").text()).isEqualTo("mail [đã ẩn]");
        assertThat(masking.mask("vào zalo.me/0912345678 đi").text()).doesNotContain("zalo.me");
        assertThat(masking.mask("chuyển khoản 1903 4567 8901 234 giúp chị").text())
                .doesNotContain("1903");
        assertThat(masking.mask("https://bit.ly/abc").masked()).isTrue();
        MaskResult normal = masking.mask("Bà đã ăn cháo lúc 7 giờ, uống 2 viên thuốc");
        assertThat(normal.masked()).isFalse();
        assertThat(normal.text()).isEqualTo("Bà đã ăn cháo lúc 7 giờ, uống 2 viên thuốc");
    }

    @Test
    @DisplayName("TC-US-11-005-1: điền biến {{tên}}; biến lạ thành rỗng, không lộ placeholder")
    void fillsTemplate() {
        assertThat(TemplateServiceImpl.fill(
                        "Xin chào {{ name }}, đơn {{bookingCode}}{{x}}", Map.of("name", "Lan", "bookingCode", "A1")))
                .isEqualTo("Xin chào Lan, đơn A1");
    }

    @Test
    @DisplayName("TC-US-11-001-1: không tắt được SOS/an toàn (400 CANNOT_DISABLE_SAFETY); loại thường tắt được")
    void mandatoryTypesStayOn() {
        NotificationPreferenceRepository repo = mock(NotificationPreferenceRepository.class);
        PreferenceServiceImpl service = new PreferenceServiceImpl(repo);
        UUID account = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("t")
                .header("alg", "RS256")
                .claim("accountId", account.toString())
                .build();
        when(repo.findByAccountIdAndType(any(), any())).thenReturn(Optional.empty());
        when(repo.findByAccountId(account)).thenReturn(List.of());

        assertThatThrownBy(() -> service.update(
                        jwt, new UpdateNotificationPreferencesRequest(Map.of(NotificationType.SOS, false))))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("CANNOT_DISABLE_SAFETY");
        service.update(
                jwt, new UpdateNotificationPreferencesRequest(Map.of(NotificationType.PAYMENT_SUCCEEDED, false)));
        verify(repo).save(any(NotificationPreference.class));

        when(repo.findByAccountIdAndType(account, NotificationType.VITAL_ALERT))
                .thenReturn(Optional.of(new NotificationPreference(account, NotificationType.VITAL_ALERT, false)));
        assertThat(service.isEnabled(account, NotificationType.VITAL_ALERT)).isTrue();
    }

    @Test
    @DisplayName("TC-US-11-007-1: retry 3 lần có backoff rồi FAILED")
    void retryPolicy() {
        Instant t0 = Instant.parse("2026-12-01T00:00:00Z");
        DeliveryAttempt attempt = DeliveryAttempt.queued(UUID.randomUUID(), DeliveryChannel.SMS, t0);
        attempt.failed("SEND_ERROR", t0);
        assertThat(attempt.getNextAttemptAt()).isEqualTo(t0.plusSeconds(60));
        attempt.failed("SEND_ERROR", t0);
        assertThat(attempt.getNextAttemptAt()).isEqualTo(t0.plusSeconds(300));
        assertThat(attempt.getStatus()).isEqualTo(DeliveryStatus.QUEUED);
        attempt.failed("SEND_ERROR", t0);
        assertThat(attempt.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(attempt.getAttempt()).isEqualTo((short) 3);
    }

    @Test
    @DisplayName(
            "TC-US-11-003-2: STOMP – chỉ người trong ca / điều phối được nghe topic ca; /topic/incidents chỉ nội bộ")
    void stompSubscriptionRules() {
        ConversationService conversations = mock(ConversationService.class);
        WsTicketChannelInterceptor interceptor =
                new WsTicketChannelInterceptor(mock(WsTicketService.class), conversations);
        UUID shift = UUID.randomUUID();
        UUID customer = UUID.randomUUID();
        when(conversations.canWatch(customer, List.of("CUSTOMER"), shift)).thenReturn(true);
        WsPrincipal customerUser = new WsPrincipal(customer.toString(), List.of("CUSTOMER"));
        WsPrincipal stranger = new WsPrincipal(UUID.randomUUID().toString(), List.of("CUSTOMER"));
        WsPrincipal dispatcher = new WsPrincipal(UUID.randomUUID().toString(), List.of("DISPATCHER"));

        assertThat(interceptor.maySubscribe(customerUser, "/user/queue/notifications"))
                .isTrue();
        assertThat(interceptor.maySubscribe(customerUser, "/topic/conversations/" + shift))
                .isTrue();
        assertThat(interceptor.maySubscribe(stranger, "/topic/conversations/" + shift))
                .isFalse();
        assertThat(interceptor.maySubscribe(customerUser, "/topic/incidents")).isFalse();
        assertThat(interceptor.maySubscribe(dispatcher, "/topic/incidents")).isTrue();
        assertThat(interceptor.maySubscribe(customerUser, "/topic/anything")).isFalse();
    }

    @Test
    @DisplayName("TC-US-11-003-3: chỉ nhận ảnh thật (magic bytes), đổi đuôi bị chặn")
    void imageMagicBytes() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
        byte[] fake = "<svg onload=alert(1)>".getBytes();
        assertThat(ConversationServiceImpl.looksLikeImage(jpeg, "jpg")).isTrue();
        assertThat(ConversationServiceImpl.looksLikeImage(fake, "png")).isFalse();
    }
}
