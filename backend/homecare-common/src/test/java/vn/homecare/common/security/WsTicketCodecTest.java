package vn.homecare.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class WsTicketCodecTest {

    private static String key() {
        byte[] k = new byte[32];
        new SecureRandom().nextBytes(k);
        return Base64.getEncoder().encodeToString(k);
    }

    private final JsonMapper json = JsonMapper.builder().build();
    private final Instant now = Instant.parse("2026-12-01T00:00:00Z");
    private final String secret = key();

    @Test
    @DisplayName("TC-US-15-003-11: vé ws hợp lệ trả đúng account + role; sai chữ ký / hết hạn / khóa khác bị từ chối")
    void signsAndVerifies() {
        WsTicketCodec codec = new WsTicketCodec(secret, json, Clock.fixed(now, ZoneOffset.UTC));
        String ticket = codec.issue("acc-1", List.of("CUSTOMER"), Duration.ofSeconds(60));

        WsTicketCodec.WsTicketClaims claims = codec.verify(ticket);
        assertThat(claims.accountId()).isEqualTo("acc-1");
        assertThat(claims.roles()).containsExactly("CUSTOMER");

        String tampered = ticket.substring(0, 5) + (ticket.charAt(5) == 'A' ? 'B' : 'A') + ticket.substring(6);
        assertThatThrownBy(() -> codec.verify(tampered)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new WsTicketCodec(key(), json, Clock.fixed(now, ZoneOffset.UTC)).verify(ticket))
                .isInstanceOf(IllegalArgumentException.class);
        WsTicketCodec later = new WsTicketCodec(secret, json, Clock.fixed(now.plusSeconds(61), ZoneOffset.UTC));
        assertThatThrownBy(() -> later.verify(ticket)).hasMessageContaining("expired");
        assertThatThrownBy(() -> codec.verify("garbage")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shortSecretIsRejected() {
        assertThatThrownBy(() ->
                        new WsTicketCodec(Base64.getEncoder().encodeToString(new byte[8]), json, Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(new WsTicketCodec("", json, Clock.systemUTC()).isConfigured())
                .isFalse();
    }
}
