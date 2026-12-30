package vn.homecare.payment.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.payment.entity.EarningLine;
import vn.homecare.payment.entity.EarningStatus;
import vn.homecare.payment.mapper.WalletMapper;
import vn.homecare.payment.repository.EarningLineRepository;
import vn.homecare.payment.repository.WalletRepository;
import vn.homecare.payment.service.LedgerService;
import vn.homecare.payment.service.WalletService;

class EarningServiceImplTest {
    @Test
    void disputedSuspensionHoldsOnlyPendingEarningsForThatCaregiver() {
        UUID caregiverId = UUID.randomUUID();
        EarningLineRepository lines = mock(EarningLineRepository.class);
        EarningLine pending = new EarningLine(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SHIFT-1",
                caregiverId,
                null,
                null,
                1000,
                100,
                0,
                0,
                900,
                EarningStatus.PENDING,
                Instant.now(),
                Instant.now());
        when(lines.findByCaregiverIdAndStatus(caregiverId, EarningStatus.PENDING))
                .thenReturn(List.of(pending));
        EarningServiceImpl service = new EarningServiceImpl(
                lines,
                mock(WalletService.class),
                mock(WalletRepository.class),
                mock(LedgerService.class),
                mock(WalletMapper.class),
                Clock.systemUTC());

        service.holdPendingEarningsForSuspendedCaregiver(caregiverId);

        assertEquals(EarningStatus.DISPUTED, pending.getStatus());
        verify(lines).save(pending);
    }
}
