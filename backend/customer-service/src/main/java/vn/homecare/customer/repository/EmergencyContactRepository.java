package vn.homecare.customer.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.customer.entity.EmergencyContact;

public interface EmergencyContactRepository extends JpaRepository<EmergencyContact, UUID> {
    List<EmergencyContact> findByCareRecipientIdOrderByPriorityAsc(UUID careRecipientId);

    void deleteByCareRecipientId(UUID careRecipientId);
}
