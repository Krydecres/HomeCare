package vn.homecare.caregiver.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverCancellation;
import vn.homecare.caregiver.event.ShiftCaregiverCancelledEvent;
import vn.homecare.caregiver.repository.CaregiverCancellationRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.storage.FileStorageService;

class CaregiverCancellationServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final CaregiverCancellationRepository cancellations = mock(CaregiverCancellationRepository.class);
    private final FileStorageService storage = mock(FileStorageService.class);
    private final CaregiverCancellationServiceImpl service = new CaregiverCancellationServiceImpl(
            caregivers, cancellations, storage, mock(AuditEventRecorder.class), "private");

    @Test
    void threeLateCancellationsWithinThirtyDaysDeductFifteenPointsAndBlockSevenDays() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = caregiver(accountId);
        List<CaregiverCancellation> saved = new ArrayList<>();
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(cancellations.findByShiftId(any()))
                .thenAnswer(inv -> saved.stream()
                        .filter(item -> item.getShiftId().equals(inv.getArgument(0)))
                        .findFirst());
        when(cancellations.save(any())).thenAnswer(inv -> {
            CaregiverCancellation item = inv.getArgument(0);
            if (!saved.contains(item)) saved.add(item);
            return item;
        });
        when(cancellations.findByCaregiverIdAndLateTrueAndWaivedAtIsNullAndCancelledAtAfter(any(), any()))
                .thenAnswer(inv -> saved.stream()
                        .filter(item -> item.isLate()
                                && item.getWaivedAt() == null
                                && item.getCancelledAt().isAfter(inv.getArgument(1)))
                        .toList());
        Instant now = Instant.now();
        for (int i = 0; i < 3; i++) {
            service.record(event(UUID.randomUUID(), accountId, true, null), now.minus(Duration.ofDays(2 - i)));
        }
        assertThat(caregiver.getReputationScore()).isEqualTo(85);
        assertThat(caregiver.getCancellationBlockedUntil()).isEqualTo(now.plus(Duration.ofDays(7)));
        assertThat(service.canReceive(accountId)).isFalse();
        service.record(event(saved.getFirst().getShiftId(), accountId, true, null), now);
        assertThat(caregiver.getReputationScore()).isEqualTo(85);
        assertThat(saved).hasSize(3);
    }

    @Test
    void earlyCancellationHasNoPenaltyAndAdminWaiverRestoresPointsAndUnblocks() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = caregiver(accountId);
        CaregiverCancellation late = new CaregiverCancellation();
        late.setShiftId(UUID.randomUUID());
        late.setCaregiverId(caregiver.getId());
        late.setCancelledAt(Instant.now());
        late.setLate(true);
        late.setEvidenceKey("caregivers/" + caregiver.getId() + "/cancellations/evidence.pdf");
        caregiver.setReputationScore(95);
        caregiver.setCancellationBlockedUntil(Instant.now().plus(Duration.ofDays(7)));
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(caregivers.findById(caregiver.getId())).thenReturn(Optional.of(caregiver));
        when(cancellations.findByShiftId(late.getShiftId())).thenReturn(Optional.of(late));
        when(cancellations.findByCaregiverIdAndLateTrueAndWaivedAtIsNullAndCancelledAtAfter(any(), any()))
                .thenReturn(List.of());
        service.waive(late.getShiftId(), UUID.randomUUID());
        assertThat(caregiver.getReputationScore()).isEqualTo(100);
        assertThat(caregiver.getCancellationBlockedUntil()).isNull();
        assertThat(service.canReceive(accountId)).isTrue();
        service.record(event(UUID.randomUUID(), accountId, false, null), Instant.now());
        assertThat(caregiver.getReputationScore()).isEqualTo(100);
    }

    private static Caregiver caregiver(UUID accountId) {
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setAccountId(accountId);
        return caregiver;
    }

    private static ShiftCaregiverCancelledEvent event(UUID shiftId, UUID accountId, boolean late, String evidenceKey) {
        return new ShiftCaregiverCancelledEvent(
                UUID.randomUUID(),
                shiftId,
                accountId,
                UUID.randomUUID(),
                "P01",
                Instant.now().plus(Duration.ofDays(1)),
                false,
                late,
                "Có việc đột xuất",
                null,
                evidenceKey);
    }
}
