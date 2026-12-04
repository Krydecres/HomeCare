package vn.homecare.customer.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.customer.entity.CareAddress;

public interface CareAddressRepository extends JpaRepository<CareAddress, UUID> {
    List<CareAddress> findByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(UUID careRecipientId);

    Optional<CareAddress> findByIdAndCareRecipientId(UUID id, UUID careRecipientId);

    Optional<CareAddress> findFirstByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(UUID careRecipientId);
}
