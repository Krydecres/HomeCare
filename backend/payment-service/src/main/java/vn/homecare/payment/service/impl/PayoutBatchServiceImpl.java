package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.dto.request.CreatePayoutBatchRequest;
import vn.homecare.payment.dto.request.MarkBatchPaidRequest;
import vn.homecare.payment.dto.response.LedgerPosting;
import vn.homecare.payment.dto.response.PayoutBatchResponse;
import vn.homecare.payment.entity.Payout;
import vn.homecare.payment.entity.PayoutBatch;
import vn.homecare.payment.entity.PayoutBatchStatus;
import vn.homecare.payment.entity.PayoutStatus;
import vn.homecare.payment.event.PayoutCompletedEvent;
import vn.homecare.payment.mapper.PayoutMapper;
import vn.homecare.payment.repository.PayoutBatchRepository;
import vn.homecare.payment.repository.PayoutRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.LedgerService;
import vn.homecare.payment.service.PayoutBatchService;

/**
 * Accountant batch disbursement with four-eyes / dual approval control (US-10-006, API-SV11-013..015, R-35).
 */
@Service
public class PayoutBatchServiceImpl implements PayoutBatchService {

    private final PayoutBatchRepository batchRepository;
    private final PayoutRepository payoutRepository;
    private final LedgerService ledgerService;
    private final PayoutMapper payoutMapper;
    private final PaymentProperties properties;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public PayoutBatchServiceImpl(
            PayoutBatchRepository batchRepository,
            PayoutRepository payoutRepository,
            LedgerService ledgerService,
            PayoutMapper payoutMapper,
            PaymentProperties properties,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            Clock clock) {
        this.batchRepository = batchRepository;
        this.payoutRepository = payoutRepository;
        this.ledgerService = ledgerService;
        this.payoutMapper = payoutMapper;
        this.properties = properties;
        this.outbox = outbox;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PayoutBatchResponse createBatch(Jwt jwt, CreatePayoutBatchRequest request) {
        List<Payout> payouts = payoutRepository.findAllById(request.payoutIds());
        if (payouts.size() != request.payoutIds().size()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "PAYOUT_NOT_FOUND", "Không tìm thấy đủ yêu cầu chi.");
        }
        long total = 0L;
        for (Payout payout : payouts) {
            if (payout.getStatus() != PayoutStatus.REQUESTED) {
                throw new BusinessException(
                        HttpStatus.CONFLICT, "INVALID_PAYOUT_STATE", "Yêu cầu chi phải ở trạng thái REQUESTED.");
            }
            total += payout.getAmountVnd();
        }

        Instant now = Instant.now(clock);
        UUID batchId = UuidV7.next(now);
        String batchCode = String.format("PB-%06d", batchRepository.nextBatchSequence());
        UUID creatorId = PaymentActor.accountId(jwt);

        PayoutBatch batch = batchRepository.save(
                new PayoutBatch(batchId, batchCode, total, payouts.size(), creatorId, "payouts/" + batchCode + ".csv"));
        for (Payout payout : payouts) {
            payout.assignToBatch(batchId);
        }
        payoutRepository.saveAll(payouts);
        audit.record("PAYOUT_BATCH_CREATED", "PayoutBatch", batchId, null);
        return payoutMapper.toBatch(batch);
    }

    @Override
    @Transactional
    public PayoutBatchResponse approveBatch(Jwt jwt, UUID batchId) {
        PayoutBatch batch = findBatch(batchId);
        UUID approverId = PaymentActor.accountId(jwt);

        if (batch.getStatus() == PayoutBatchStatus.CREATED) {
            if (approverId.equals(batch.getCreatedBy())) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN, "SAME_APPROVER", "Người tạo lô chi không thể tự duyệt.");
            }
            boolean needsSecond = batch.getTotalAmountVnd() > properties.dualApprovalThresholdOrDefault();
            batch.recordFirstApproval(approverId, needsSecond);
        } else if (batch.getStatus() == PayoutBatchStatus.PENDING_SECOND_APPROVAL) {
            if (approverId.equals(batch.getCreatedBy()) || approverId.equals(batch.getApprovedBy())) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN,
                        "SAME_APPROVER",
                        "Lô chi vượt ngưỡng cần kế toán thứ 2 khác người tạo và người duyệt 1.");
            }
            batch.recordSecondApproval(approverId);
        } else {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_BATCH_STATE", "Lô chi không ở trạng thái chờ duyệt.");
        }

        batchRepository.save(batch);
        if (batch.getStatus() == PayoutBatchStatus.APPROVED) {
            List<Payout> payouts = payoutRepository.findByBatchId(batchId);
            payouts.forEach(Payout::markApproved);
            payoutRepository.saveAll(payouts);
        }
        audit.record("PAYOUT_BATCH_APPROVED", "PayoutBatch", batchId, null);
        return payoutMapper.toBatch(batch);
    }

    @Override
    @Transactional
    public PayoutBatchResponse markBatchPaid(Jwt jwt, UUID batchId, MarkBatchPaidRequest request) {
        PayoutBatch batch = findBatch(batchId);
        if (batch.getStatus() != PayoutBatchStatus.APPROVED) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "BATCH_NOT_APPROVED",
                    "Lô chi cần được duyệt đầy đủ trước khi đánh dấu đã chuyển.");
        }
        Instant now = Instant.now(clock);
        batch.markPaid(request.externalBatchRef().trim(), now);
        batchRepository.save(batch);

        List<Payout> payouts = payoutRepository.findByBatchId(batchId);
        List<UUID> walletIds = new ArrayList<>();
        for (Payout payout : payouts) {
            payout.markPaid();
            walletIds.add(payout.getWalletId());
        }
        payoutRepository.saveAll(payouts);

        if (batch.getTotalAmountVnd() > 0) {
            ledgerService.recordJournal(
                    "PAYOUT_BATCH",
                    batchId,
                    "Disbursement batch " + batch.getBatchCode(),
                    List.of(
                            LedgerPosting.debit("PAYOUT_RESERVED", batch.getTotalAmountVnd()),
                            LedgerPosting.credit("CASH_CLEARING", batch.getTotalAmountVnd())));
        }

        outbox.record(
                "PayoutBatch",
                batchId,
                "payout.completed",
                new PayoutCompletedEvent(
                        batchId,
                        batch.getBatchCode(),
                        batch.getTotalAmountVnd(),
                        batch.getPayoutCount(),
                        batch.getExternalBatchRef(),
                        walletIds,
                        now));
        audit.record("PAYOUT_BATCH_PAID", "PayoutBatch", batchId, null);
        return payoutMapper.toBatch(batch);
    }

    private PayoutBatch findBatch(UUID batchId) {
        return batchRepository
                .findById(batchId)
                .orElseThrow(
                        () -> new BusinessException(HttpStatus.NOT_FOUND, "BATCH_NOT_FOUND", "Không tìm thấy lô chi."));
    }
}
