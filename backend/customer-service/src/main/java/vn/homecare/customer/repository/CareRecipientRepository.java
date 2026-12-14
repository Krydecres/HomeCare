package vn.homecare.customer.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.customer.entity.CareRecipient;

public interface CareRecipientRepository extends JpaRepository<CareRecipient, UUID> {
    List<CareRecipient> findByOwnerCustomerIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID ownerCustomerId);

    List<CareRecipient> findByIdInAndDeletedAtIsNull(Collection<UUID> ids);

    Optional<CareRecipient> findByIdAndDeletedAtIsNull(UUID id);

    Optional<CareRecipient> findFirstByElderAccountIdAndDeletedAtIsNull(UUID elderAccountId);

    long countByOwnerCustomerIdAndDeletedAtIsNull(UUID ownerCustomerId);
}
