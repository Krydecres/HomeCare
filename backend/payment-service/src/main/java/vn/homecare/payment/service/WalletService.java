package vn.homecare.payment.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.response.WalletResponse;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;

/** Caregiver and Partner Organization wallet balance management (US-10-004, US-10-015). */
public interface WalletService {

    Wallet getOrCreateWallet(WalletOwnerType ownerType, UUID ownerId);

    WalletResponse getMyWallet(Jwt jwt);

    boolean hasNonZeroBalance(UUID ownerId);
}
