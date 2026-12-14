package vn.homecare.customer.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.customer.entity.GuardianRole;
import vn.homecare.customer.entity.Guardianship;

public interface GuardianshipRepository extends JpaRepository<Guardianship, UUID> {
    List<Guardianship> findByCareRecipientIdAndRevokedAtIsNullOrderByCreatedAtAsc(UUID careRecipientId);

    List<Guardianship> findByCustomerIdAndAcceptedAtIsNotNullAndRevokedAtIsNull(UUID customerId);

    Optional<Guardianship> findByCareRecipientIdAndCustomerIdAndRevokedAtIsNull(UUID careRecipientId, UUID customerId);

    Optional<Guardianship> findByInviteTokenHashAndRevokedAtIsNull(String inviteTokenHash);

    boolean existsByCareRecipientIdAndInvitedPhoneHashAndRevokedAtIsNull(UUID careRecipientId, String invitedPhoneHash);

    long countByCareRecipientIdAndGuardianRoleAndRevokedAtIsNull(UUID careRecipientId, GuardianRole role);
}
