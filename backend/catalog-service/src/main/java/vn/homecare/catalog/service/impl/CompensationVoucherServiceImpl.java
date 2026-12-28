package vn.homecare.catalog.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.entity.DiscountType;
import vn.homecare.catalog.entity.PolicyStatus;
import vn.homecare.catalog.entity.Promotion;
import vn.homecare.catalog.repository.PolicyVersionRepository;
import vn.homecare.catalog.repository.PromotionRepository;
import vn.homecare.catalog.service.CompensationVoucherService;
import vn.homecare.common.outbox.OutboxEventRecorder;

@Service
public class CompensationVoucherServiceImpl implements CompensationVoucherService {
    private final PromotionRepository promotions;
    private final PolicyVersionRepository policies;
    private final OutboxEventRecorder outbox;
    private final Clock clock;
    private final long percent;
    private final long capVnd;
    private final int validDays;

    public CompensationVoucherServiceImpl(
            PromotionRepository promotions,
            PolicyVersionRepository policies,
            OutboxEventRecorder outbox,
            Clock clock,
            @Value("${homecare.compensation.replacement-percent:10}") long percent,
            @Value("${homecare.compensation.replacement-cap-vnd:100000}") long capVnd,
            @Value("${homecare.compensation.replacement-valid-days:30}") int validDays) {
        this.promotions = promotions;
        this.policies = policies;
        this.outbox = outbox;
        this.clock = clock;
        this.percent = percent;
        this.capVnd = capVnd;
        this.validDays = validDays;
        if (percent < 1 || percent > 100 || capVnd < 1 || validDays < 1) {
            throw new IllegalArgumentException("Replacement voucher policy must have positive bounded values");
        }
    }

    @Override
    @Transactional
    public void issueForUnfilledReplacement(UUID shiftId, UUID customerAccountId, long shiftPriceVnd) {
        if (shiftId == null || customerAccountId == null || shiftPriceVnd <= 0) return;
        String code =
                "RC-" + shiftId.toString().replace("-", "").substring(0, 27).toUpperCase();
        if (promotions.existsByCodeIgnoreCase(code)) return;
        Instant now = Instant.now(clock);
        var activePolicy = policies.findFirstByStatusOrderByPolicyVersionDesc(PolicyStatus.ACTIVE)
                .filter(policy -> !policy.getEffectiveFrom().isAfter(now));
        long appliedPercent = activePolicy
                .map(p -> p.getOperationalParams().get("replacementVoucherPercent"))
                .map(Integer::longValue)
                .orElse(percent);
        long appliedCap = activePolicy
                .map(p -> p.getOperationalParams().get("replacementVoucherCapVnd"))
                .map(Integer::longValue)
                .orElse(capVnd);
        int appliedDays = activePolicy
                .map(p -> p.getOperationalParams().get("replacementVoucherValidDays"))
                .orElse(validDays);
        long amountVnd = Math.min(
                (shiftPriceVnd / 100L) * appliedPercent + ((shiftPriceVnd % 100L) * appliedPercent) / 100L, appliedCap);
        if (amountVnd < 1) return;
        Promotion voucher = new Promotion();
        voucher.setCode(code);
        voucher.setName("Bồi thường ca không tìm được người thay");
        voucher.setDiscountType(DiscountType.AMOUNT);
        voucher.setDiscountValue(amountVnd);
        voucher.setMaxDiscountVnd(amountVnd);
        voucher.setMinOrderVnd(0);
        voucher.setMaxUses(1);
        voucher.setOnePerAccount(true);
        voucher.setCompensationVoucher(true);
        voucher.setTargetAccountId(customerAccountId);
        voucher.setValidFrom(now);
        voucher.setValidTo(now.plus(Duration.ofDays(appliedDays)));
        voucher.setActive(true);
        Promotion saved = promotions.save(voucher);
        outbox.record(
                "Promotion",
                saved.getId(),
                "catalog.compensation-voucher-issued",
                Map.of(
                        "shiftId",
                        shiftId,
                        "customerAccountId",
                        customerAccountId,
                        "code",
                        code,
                        "amountVnd",
                        amountVnd));
    }
}
