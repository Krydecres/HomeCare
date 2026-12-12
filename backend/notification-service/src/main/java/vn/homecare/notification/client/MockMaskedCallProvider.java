package vn.homecare.notification.client;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Mock of the masked-call provider (US-11-004 AC: "bản mock = gọi qua số tổng đài điều phối"): the caller dials the
 * dispatcher hotline and types a 6-digit extension; the dispatcher connects the call.
 */
public class MockMaskedCallProvider implements MaskedCallProvider {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final String hotline;
    private final Clock clock;

    public MockMaskedCallProvider(String hotline, Clock clock) {
        this.hotline = hotline;
        this.clock = clock;
    }

    @Override
    public MaskedCallSession open(UUID shiftId, UUID callerAccountId, UUID calleeAccountId) {
        String extension = String.format("%06d", RANDOM.nextInt(1_000_000));
        return new MaskedCallSession(hotline, extension, Instant.now(clock).plus(Duration.ofMinutes(10)));
    }
}
