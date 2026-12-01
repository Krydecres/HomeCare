package vn.homecare.gateway.config;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.security.WsTicketCodec;

/** Signer of ws-tickets (OQ-042). Secret = env WS_TICKET_SECRET, shared only with notification-service. */
@Configuration
public class WsTicketConfig {

    @Bean
    public WsTicketCodec wsTicketCodec(
            @Value("${homecare.security.ws-ticket-secret:}") String secret, JsonMapper jsonMapper) {
        return new WsTicketCodec(secret, jsonMapper, Clock.systemUTC());
    }
}
