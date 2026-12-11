package vn.homecare.payment.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.payment.entity.BankAccount;
import vn.homecare.payment.entity.WalletOwnerType;

public interface BankAccountRepository extends JpaRepository<BankAccount, UUID> {

    Optional<BankAccount> findByOwnerTypeAndOwnerId(WalletOwnerType ownerType, UUID ownerId);
}
