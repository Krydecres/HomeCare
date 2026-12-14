package vn.homecare.notification.security;

import java.security.Principal;
import java.util.List;

/** User of a STOMP session, from the ws-ticket (OQ-042). {@link #getName()} = accountId, used for /user/queue/*. */
public record WsPrincipal(String accountId, List<String> roles) implements Principal {

    @Override
    public String getName() {
        return accountId;
    }
}
