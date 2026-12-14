package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.entity.Penalty;
import vn.homecare.payment.repository.PenaltyRepository;
import vn.homecare.payment.service.PenaltyService;

@Service
public class PenaltyServiceImpl implements PenaltyService {

    private final PenaltyRepository penaltyRepository;
    private final Clock clock;

    public PenaltyServiceImpl(PenaltyRepository penaltyRepository, Clock clock) {
        this.penaltyRepository = penaltyRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void recordPenalty(
            String subjectType, UUID subjectId, UUID shiftId, long amountVnd, String reason, String status) {
        penaltyRepository.save(new Penalty(
                UuidV7.next(Instant.now(clock)), subjectType, subjectId, shiftId, amountVnd, reason, status));
    }
}
