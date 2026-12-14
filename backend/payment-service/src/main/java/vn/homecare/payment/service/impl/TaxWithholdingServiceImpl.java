package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.entity.TaxWithholding;
import vn.homecare.payment.repository.TaxWithholdingRepository;
import vn.homecare.payment.service.TaxWithholdingService;

@Service
public class TaxWithholdingServiceImpl implements TaxWithholdingService {

    private static final DateTimeFormatter PERIOD_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final TaxWithholdingRepository taxRepository;
    private final Clock clock;

    public TaxWithholdingServiceImpl(TaxWithholdingRepository taxRepository, Clock clock) {
        this.taxRepository = taxRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void recordWithholding(UUID caregiverId, Instant completedAt, long taxableVnd, long withheldVnd) {
        if (taxableVnd <= 0 && withheldVnd <= 0) {
            return;
        }
        String period = PERIOD_FMT.format(completedAt != null ? completedAt : Instant.now(clock));
        TaxWithholding record = taxRepository
                .findByCaregiverIdAndPeriod(caregiverId, period)
                .orElseGet(() -> new TaxWithholding(UuidV7.next(Instant.now(clock)), caregiverId, period, 0L, 0L));
        record.accumulate(taxableVnd, withheldVnd);
        taxRepository.save(record);
    }

    @Override
    @Transactional(readOnly = true)
    public long getTotalWithheldForPeriod(String period) {
        return taxRepository.sumWithheldForPeriod(period);
    }
}
