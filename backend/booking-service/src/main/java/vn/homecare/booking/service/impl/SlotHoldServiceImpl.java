package vn.homecare.booking.service.impl;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.service.SlotHoldService;

/** Redis TTL lock for temporary 10-minute caregiver slot holds (US-05-013). */
@Service
public class SlotHoldServiceImpl implements SlotHoldService {

    private static final String KEY_PREFIX = "booking:hold:caregiver:";

    private final StringRedisTemplate redis;
    private final BookingProperties properties;

    public SlotHoldServiceImpl(StringRedisTemplate redis, BookingProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    @Override
    public boolean acquireHold(UUID caregiverId, Instant startAt, Instant endAt, UUID bookingId) {
        String key = holdKey(caregiverId, startAt, endAt);
        Boolean acquired = redis.opsForValue().setIfAbsent(key, bookingId.toString(), properties.slotHoldTtl());
        return Boolean.TRUE.equals(acquired);
    }

    @Override
    public void releaseHold(UUID caregiverId, Instant startAt, Instant endAt) {
        if (caregiverId == null || startAt == null || endAt == null) {
            return;
        }
        redis.delete(holdKey(caregiverId, startAt, endAt));
    }

    private static String holdKey(UUID caregiverId, Instant startAt, Instant endAt) {
        return KEY_PREFIX + caregiverId + ":" + startAt.getEpochSecond() + ":" + endAt.getEpochSecond();
    }
}
