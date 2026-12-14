package vn.homecare.notification.security;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import vn.homecare.common.security.WsTicketCodec.WsTicketClaims;
import vn.homecare.notification.service.ConversationService;
import vn.homecare.notification.service.WsTicketService;

/**
 * Security of {@code /ws} (OQ-042, R-35 core – owner TV1):
 *
 * <ul>
 *   <li>CONNECT must carry header {@code ticket} = one-time ws-ticket from the gateway; otherwise the session is refused.
 *   <li>SUBSCRIBE is allowed only to: {@code /user/queue/**} (own messages), {@code /topic/incidents}
 *       (DISPATCHER/ADMIN), {@code /topic/conversations/{shiftId}} and {@code /topic/visits/{shiftId}} (participants of
 *       the shift or DISPATCHER/ADMIN).
 *   <li>Client SEND is refused: messages are sent through the REST API so they are validated, masked and stored.
 * </ul>
 */
public class WsTicketChannelInterceptor implements ChannelInterceptor {

    private static final Pattern SHIFT_TOPIC = Pattern.compile("^/topic/(conversations|visits)/([0-9a-fA-F-]{36})$");
    private static final Set<String> STAFF = Set.of("DISPATCHER", "ADMIN");

    private final WsTicketService ticketService;
    private final ConversationService conversationService;

    public WsTicketChannelInterceptor(WsTicketService ticketService, ConversationService conversationService) {
        this.ticketService = ticketService;
        this.conversationService = conversationService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT) {
            try {
                WsTicketClaims claims = ticketService.authenticate(accessor.getFirstNativeHeader("ticket"));
                accessor.setUser(new WsPrincipal(claims.accountId(), claims.roles()));
            } catch (RuntimeException e) {
                throw new MessageDeliveryException("WS_TICKET_INVALID");
            }
            return message;
        }
        if (command == StompCommand.SUBSCRIBE) {
            if (!(accessor.getUser() instanceof WsPrincipal user) || !maySubscribe(user, accessor.getDestination())) {
                throw new MessageDeliveryException("WS_FORBIDDEN");
            }
            return message;
        }
        if (command == StompCommand.SEND) {
            throw new MessageDeliveryException("WS_SEND_NOT_ALLOWED");
        }
        return message;
    }

    public boolean maySubscribe(WsPrincipal user, String destination) {
        if (destination == null) {
            return false;
        }
        if (destination.startsWith("/user/queue/")) {
            return true;
        }
        List<String> roles = user.roles() == null ? List.of() : user.roles();
        if ("/topic/incidents".equals(destination)) {
            return roles.stream().anyMatch(STAFF::contains);
        }
        Matcher shift = SHIFT_TOPIC.matcher(destination);
        if (shift.matches()) {
            try {
                return conversationService.canWatch(
                        UUID.fromString(user.accountId()), roles, UUID.fromString(shift.group(2)));
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        return false;
    }
}
