package vn.homecare.payment.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    Optional<Wallet> findByOwnerTypeAndOwnerId(WalletOwnerType ownerType, UUID ownerId);

    List<Wallet> findByOwnerId(UUID ownerId);
}
