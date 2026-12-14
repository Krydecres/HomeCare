package vn.homecare.notification.service.impl;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.security.WsTicketCodec;
import vn.homecare.common.security.WsTicketCodec.WsTicketClaims;
import vn.homecare.notification.repository.WsTicketUseRepository;
import vn.homecare.notification.service.WsTicketService;

@Service
public class WsTicketServiceImpl implements WsTicketService {

    private final WsTicketCodec codec;
    private final WsTicketUseRepository uses;
    private final Clock clock;

    public WsTicketServiceImpl(WsTicketCodec codec, WsTicketUseRepository uses, Clock clock) {
        this.codec = codec;
        this.uses = uses;
        this.clock = clock;
    }

    @Override
    @Transactional
    public WsTicketClaims authenticate(String ticket) {
        WsTicketClaims claims = codec.verify(ticket);
        if (uses.markUsed(claims.ticketId(), claims.expiresAt()) == 0) {
            throw new IllegalArgumentException("ticket already used");
        }
        return claims;
    }

    @Override
    @Transactional
    public int purgeExpired() {
        return uses.deleteExpired(Instant.now(clock));
    }
}
