package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.payment.dto.request.EarningSearchRequest;
import vn.homecare.payment.dto.response.EarningLineResponse;
import vn.homecare.payment.dto.response.LedgerPosting;
import vn.homecare.payment.entity.EarningLine;
import vn.homecare.payment.entity.EarningStatus;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;
import vn.homecare.payment.mapper.WalletMapper;
import vn.homecare.payment.repository.EarningLineRepository;
import vn.homecare.payment.repository.WalletRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.EarningService;
import vn.homecare.payment.service.LedgerService;
import vn.homecare.payment.service.WalletService;

@Service
public class EarningServiceImpl implements EarningService {

    private final EarningLineRepository earningLineRepository;
    private final WalletService walletService;
    private final WalletRepository walletRepository;
    private final LedgerService ledgerService;
    private final WalletMapper walletMapper;
    private final Clock clock;

    public EarningServiceImpl(
            EarningLineRepository earningLineRepository,
            WalletService walletService,
            WalletRepository walletRepository,
            LedgerService ledgerService,
            WalletMapper walletMapper,
            Clock clock) {
        this.earningLineRepository = earningLineRepository;
        this.walletService = walletService;
        this.walletRepository = walletRepository;
        this.ledgerService = ledgerService;
        this.walletMapper = walletMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Page<EarningLineResponse> listMyEarnings(Jwt jwt, EarningSearchRequest request) {
        UUID caregiverId = PaymentActor.accountId(jwt);
        Wallet wallet = walletService.getOrCreateWallet(WalletOwnerType.CAREGIVER, caregiverId);
        Instant from =
                (request != null && request.from() != null) ? request.from() : Instant.parse("2000-01-01T00:00:00Z");
        Instant to = (request != null && request.to() != null) ? request.to() : Instant.parse("2100-01-01T00:00:00Z");
        PageRequest pageable = PageRequest.of(
                request == null ? 0 : request.pageOrDefault(),
                request == null ? 20 : request.sizeOrDefault(),
                Sort.by(Sort.Direction.DESC, "completedAt"));
        return earningLineRepository
                .searchByWallet(wallet.getId(), from, to, pageable)
                .map(walletMapper::toEarningLine);
    }

    @Override
    @Transactional
    public int releaseEligibleEarnings() {
        Instant now = Instant.now(clock);
        List<EarningLine> due = earningLineRepository.findReleasableEarnings(now);
        int released = 0;
        for (EarningLine line : due) {
            line.markAvailable();
            earningLineRepository.save(line);

            Wallet caregiverWallet = walletService.getOrCreateWallet(WalletOwnerType.CAREGIVER, line.getCaregiverId());
            caregiverWallet.releasePendingToAvailable(line.getNetVnd());
            walletRepository.save(caregiverWallet);
            if (line.getNetVnd() > 0) {
                ledgerService.recordJournal(
                        "EARNING_RELEASE",
                        line.getId(),
                        "24h escrow release for shift " + line.getShiftCode(),
                        List.of(
                                LedgerPosting.debit("CAREGIVER_PENDING", line.getNetVnd()),
                                LedgerPosting.credit("CAREGIVER_AVAILABLE", line.getNetVnd())));
            }

            if (line.getPartnerOrgId() != null && line.getPartnerShareVnd() > 0) {
                Wallet partnerWallet =
                        walletService.getOrCreateWallet(WalletOwnerType.PARTNER_ORG, line.getPartnerOrgId());
                partnerWallet.releasePendingToAvailable(line.getPartnerShareVnd());
                walletRepository.save(partnerWallet);
                ledgerService.recordJournal(
                        "PARTNER_RELEASE",
                        line.getId(),
                        "Partner share release for shift " + line.getShiftCode(),
                        List.of(
                                LedgerPosting.debit("PARTNER_PENDING", line.getPartnerShareVnd()),
                                LedgerPosting.credit("PARTNER_AVAILABLE", line.getPartnerShareVnd())));
            }
            released++;
        }
        return released;
    }

    @Override
    @Transactional
    public void holdEarningsForDispute(UUID bookingId) {
        for (EarningLine line : earningLineRepository.findByBookingId(bookingId)) {
            if (line.getStatus() == EarningStatus.PENDING || line.getStatus() == EarningStatus.AVAILABLE) {
                line.markDisputed();
                earningLineRepository.save(line);
            }
        }
    }

    @Override
    @Transactional
    public void holdPendingEarningsForSuspendedCaregiver(UUID caregiverId) {
        for (EarningLine line : earningLineRepository.findByCaregiverIdAndStatus(caregiverId, EarningStatus.PENDING)) {
            line.markDisputed();
            earningLineRepository.save(line);
        }
    }

    @Override
    @Transactional
    public void releaseDisputedEarnings(UUID bookingId, boolean favorCustomer) {
        if (favorCustomer) {
            return;
        }
        Instant now = Instant.now(clock);
        for (EarningLine line : earningLineRepository.findByBookingId(bookingId)) {
            if (line.getStatus() == EarningStatus.DISPUTED) {
                EarningStatus next =
                        line.getAvailableAt().isAfter(now) ? EarningStatus.PENDING : EarningStatus.AVAILABLE;
                line.resolveDispute(next);
                earningLineRepository.save(line);
            }
        }
    }
}
