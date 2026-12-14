package vn.homecare.customer.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.customer.entity.RecipientConsent;
import vn.homecare.customer.entity.RecipientConsentType;

public interface RecipientConsentRepository extends JpaRepository<RecipientConsent, UUID> {
    List<RecipientConsent> findByCareRecipientIdOrderByGivenAtDesc(UUID careRecipientId);

    Optional<RecipientConsent> findFirstByCareRecipientIdAndConsentTypeOrderByGivenAtDesc(
            UUID careRecipientId, RecipientConsentType consentType);
}
