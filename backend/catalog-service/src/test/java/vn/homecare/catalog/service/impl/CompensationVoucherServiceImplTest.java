package vn.homecare.catalog.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.homecare.catalog.entity.PolicyStatus;
import vn.homecare.catalog.entity.PolicyVersion;
import vn.homecare.catalog.entity.Promotion;
import vn.homecare.catalog.repository.PolicyVersionRepository;
import vn.homecare.catalog.repository.PromotionRepository;
import vn.homecare.common.outbox.OutboxEventRecorder;

@ExtendWith(MockitoExtension.class)
class CompensationVoucherServiceImplTest {
    @Mock
    PromotionRepository promotions;

    @Mock
    PolicyVersionRepository policies;

    @Mock
    OutboxEventRecorder outbox;

    @Test
    void issuesOneTargetedVoucherWithConfiguredDiscountAndEvent() {
        UUID shiftId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(promotions.save(any(Promotion.class))).thenAnswer(call -> call.getArgument(0));
        var service = new CompensationVoucherServiceImpl(
                promotions,
                policies,
                outbox,
                Clock.fixed(Instant.parse("2026-12-28T00:00:00Z"), ZoneOffset.UTC),
                10,
                100_000,
                30);

        service.issueForUnfilledReplacement(shiftId, customerId, 800_000);

        ArgumentCaptor<Promotion> saved = ArgumentCaptor.forClass(Promotion.class);
        verify(promotions).save(saved.capture());
        assertThat(saved.getValue().getTargetAccountId()).isEqualTo(customerId);
        assertThat(saved.getValue().getDiscountValue()).isEqualTo(80_000);
        assertThat(saved.getValue().getMaxDiscountVnd()).isEqualTo(80_000);
        assertThat(saved.getValue().getMaxUses()).isEqualTo(1);
        assertThat(saved.getValue().isCompensationVoucher()).isTrue();
        verify(outbox).record(eq("Promotion"), any(), eq("catalog.compensation-voucher-issued"), any(Map.class));
    }

    @Test
    void duplicateShiftDoesNotIssueAnotherVoucher() {
        UUID shiftId = UUID.randomUUID();
        String code =
                "RC-" + shiftId.toString().replace("-", "").substring(0, 27).toUpperCase();
        when(promotions.existsByCodeIgnoreCase(code)).thenReturn(true);
        var service =
                new CompensationVoucherServiceImpl(promotions, policies, outbox, Clock.systemUTC(), 10, 100_000, 30);

        service.issueForUnfilledReplacement(shiftId, UUID.randomUUID(), 500_000);

        verify(promotions, never()).save(any());
        verify(outbox, never()).record(any(), any(), any(), any());
    }

    @Test
    void voucherValueIsCappedAtOneHundredThousandDong() {
        when(promotions.save(any(Promotion.class))).thenAnswer(call -> call.getArgument(0));
        var service =
                new CompensationVoucherServiceImpl(promotions, policies, outbox, Clock.systemUTC(), 10, 100_000, 30);
        service.issueForUnfilledReplacement(UUID.randomUUID(), UUID.randomUUID(), 2_000_000);
        ArgumentCaptor<Promotion> saved = ArgumentCaptor.forClass(Promotion.class);
        verify(promotions).save(saved.capture());
        assertThat(saved.getValue().getDiscountValue()).isEqualTo(100_000);
    }

    @Test
    void adminPolicyVersionOverridesVoucherAmountAndValidity() {
        PolicyVersion active = new PolicyVersion();
        active.setEffectiveFrom(Instant.parse("2026-12-27T00:00:00Z"));
        active.setOperationalParams(Map.of(
                "replacementVoucherPercent", 5, "replacementVoucherCapVnd", 50_000, "replacementVoucherValidDays", 7));
        when(policies.findFirstByStatusOrderByPolicyVersionDesc(PolicyStatus.ACTIVE))
                .thenReturn(Optional.of(active));
        when(promotions.save(any(Promotion.class))).thenAnswer(call -> call.getArgument(0));
        Instant now = Instant.parse("2026-12-28T00:00:00Z");
        var service = new CompensationVoucherServiceImpl(
                promotions, policies, outbox, Clock.fixed(now, ZoneOffset.UTC), 10, 100_000, 30);

        service.issueForUnfilledReplacement(UUID.randomUUID(), UUID.randomUUID(), 800_000);

        ArgumentCaptor<Promotion> saved = ArgumentCaptor.forClass(Promotion.class);
        verify(promotions).save(saved.capture());
        assertThat(saved.getValue().getDiscountValue()).isEqualTo(40_000);
        assertThat(saved.getValue().getValidTo()).isEqualTo(now.plusSeconds(7L * 86400));
    }
}
