package vn.homecare.notification.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import vn.homecare.notification.security.WsTicketChannelInterceptor;
import vn.homecare.notification.service.ConversationService;
import vn.homecare.notification.service.WsTicketService;

/**
 * WebSocket {@code /ws} with STOMP (API-SV12-010, OQ-042): reached by the browser through nginx (same origin), never
 * through the MVC gateway. Simple in-memory broker – enough for one instance in the pilot; a RabbitMQ STOMP relay can
 * replace it later without changing clients.
 */
@Configuration
@EnableWebSocketMessageBroker
public class StompConfig implements WebSocketMessageBrokerConfigurer {

    private final NotificationProperties properties;
    private final WsTicketService ticketService;
    private final ConversationService conversationService;

    public StompConfig(
            NotificationProperties properties,
            @Lazy WsTicketService ticketService,
            @Lazy ConversationService conversationService) {
        this.properties = properties;
        this.ticketService = ticketService;
        this.conversationService = conversationService;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOrigins(properties.webUrl());
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue")
                .setHeartbeatValue(new long[] {10_000, 10_000})
                .setTaskScheduler(heartbeatScheduler());
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new WsTicketChannelInterceptor(ticketService, conversationService));
    }

    private static org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler heartbeatScheduler() {
        var scheduler = new org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("ws-heartbeat-");
        scheduler.initialize();
        return scheduler;
    }
}
