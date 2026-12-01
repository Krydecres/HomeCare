package vn.homecare.notification.service;

import vn.homecare.common.security.WsTicketCodec.WsTicketClaims;

/** STOMP CONNECT authentication with the gateway's one-time ws-ticket (OQ-042). */
public interface WsTicketService {

    /** Valid, unexpired, never used before – otherwise {@link IllegalArgumentException}. */
    WsTicketClaims authenticate(String ticket);

    int purgeExpired();
}
