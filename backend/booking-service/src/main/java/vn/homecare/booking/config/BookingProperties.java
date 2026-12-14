package vn.homecare.booking.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Operational configuration properties for booking-service ({@code homecare.booking.*}). */
@ConfigurationProperties(prefix = "homecare.booking")
public record BookingProperties(
        Duration quoteTtl,
        Duration slotHoldTtl,
        Duration pendingPaymentTtl,
        int travelBufferMinutes,
        int minLeadTimeHours,
        int maxAdvanceDays,
        int maxShiftHours) {

    public BookingProperties {
        quoteTtl = quoteTtl == null ? Duration.ofMinutes(15) : quoteTtl;
        slotHoldTtl = slotHoldTtl == null ? Duration.ofMinutes(10) : slotHoldTtl;
        pendingPaymentTtl = pendingPaymentTtl == null ? Duration.ofMinutes(15) : pendingPaymentTtl;
        travelBufferMinutes = travelBufferMinutes <= 0 ? 30 : travelBufferMinutes;
        minLeadTimeHours = minLeadTimeHours <= 0 ? 4 : minLeadTimeHours;
        maxAdvanceDays = maxAdvanceDays <= 0 ? 60 : maxAdvanceDays;
        maxShiftHours = maxShiftHours <= 0 ? 12 : maxShiftHours;
    }
}
