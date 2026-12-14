package vn.homecare.notification.service;

import java.util.List;
import java.util.UUID;

/** Reliable delivery per channel with retries (US-11-007): Web Push, e-mail, SMS. */
public interface DeliveryService {

    /** Sends every queued attempt that is due (scheduler, every few seconds). Returns how many were processed. */
    int deliverDue();

    /** Sends these attempts right away (critical notifications such as SOS, after commit). */
    void deliverNow(List<UUID> attemptIds);
}
