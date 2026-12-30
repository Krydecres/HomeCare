package vn.homecare.gateway.security;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;

/**
 * Lets only one request per account refresh the access token at a time (US-15-003, US-15-007). Keycloak accepts a refresh
 * token once ({@code refreshTokenMaxReuse = 0}); a page that sends several API calls at the moment the access token
 * expires used to reuse it, which dropped the tokens of the whole session. The waiting requests load the authorized
 * client again after the lock and find the new token. Works per gateway instance, like the in-memory client store.
 */
public class SingleFlightAuthorizedClientManager implements OAuth2AuthorizedClientManager {

    private static final int STRIPES = 64;

    private final OAuth2AuthorizedClientManager delegate;
    private final Lock[] locks = new Lock[STRIPES];

    public SingleFlightAuthorizedClientManager(OAuth2AuthorizedClientManager delegate) {
        this.delegate = delegate;
        for (int i = 0; i < STRIPES; i++) {
            locks[i] = new ReentrantLock();
        }
    }

    @Override
    public OAuth2AuthorizedClient authorize(OAuth2AuthorizeRequest request) {
        Lock lock = locks[Math.floorMod(request.getPrincipal().getName().hashCode(), STRIPES)];
        lock.lock();
        try {
            return delegate.authorize(request);
        } finally {
            lock.unlock();
        }
    }
}
