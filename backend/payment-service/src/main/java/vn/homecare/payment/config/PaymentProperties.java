package vn.homecare.payment.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Payment gateway, escrow release, dual-approval, tax and payout settings (R-17). */
@ConfigurationProperties(prefix = "homecare.payment")
public record PaymentProperties(
        String vnpayTmnCode,
        String vnpayHashSecret,
        String vnpayPayUrl,
        String vnpayReturnUrl,
        String vnpayAllowedIps,
        String momoPartnerCode,
        String momoAccessKey,
        String momoSecretKey,
        String momoPayUrl,
        String momoReturnUrl,
        long minPayoutVnd,
        long dualApprovalThresholdVnd,
        int earningReleaseHours,
        int tipWindowDays,
        int bankChangeLockHours,
        boolean taxWithholdingEnabled,
        int taxWithholdingBps,
        int defaultPartnerShareBps,
        Duration releasePollDelay) {

    public long minPayoutVndOrDefault() {
        return minPayoutVnd > 0 ? minPayoutVnd : 100_000L;
    }

    public long dualApprovalThresholdOrDefault() {
        return dualApprovalThresholdVnd > 0 ? dualApprovalThresholdVnd : 2_000_000L;
    }

    public int earningReleaseHoursOrDefault() {
        return earningReleaseHours > 0 ? earningReleaseHours : 24;
    }

    public int tipWindowDaysOrDefault() {
        return tipWindowDays > 0 ? tipWindowDays : 7;
    }

    public int bankChangeLockHoursOrDefault() {
        return bankChangeLockHours > 0 ? bankChangeLockHours : 24;
    }

    public int defaultPartnerShareBpsOrDefault() {
        return defaultPartnerShareBps > 0 ? defaultPartnerShareBps : 500;
    }
}
