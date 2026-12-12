package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.dto.response.WalletResponse;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;
import vn.homecare.payment.mapper.WalletMapper;
import vn.homecare.payment.repository.WalletRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.WalletService;

@Service
public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;
    private final WalletMapper walletMapper;
    private final Clock clock;

    public WalletServiceImpl(WalletRepository walletRepository, WalletMapper walletMapper, Clock clock) {
        this.walletRepository = walletRepository;
        this.walletMapper = walletMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Wallet getOrCreateWallet(WalletOwnerType ownerType, UUID ownerId) {
        return walletRepository
                .findByOwnerTypeAndOwnerId(ownerType, ownerId)
                .orElseGet(
                        () -> walletRepository.save(new Wallet(UuidV7.next(Instant.now(clock)), ownerType, ownerId)));
    }

    @Override
    @Transactional
    public WalletResponse getMyWallet(Jwt jwt) {
        UUID caregiverId = PaymentActor.accountId(jwt);
        Wallet wallet = getOrCreateWallet(WalletOwnerType.CAREGIVER, caregiverId);
        return walletMapper.toResponse(wallet);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasNonZeroBalance(UUID ownerId) {
        return walletRepository.findByOwnerId(ownerId).stream()
                .anyMatch(w -> w.getPendingVnd() > 0 || w.getAvailableVnd() > 0);
    }
}
