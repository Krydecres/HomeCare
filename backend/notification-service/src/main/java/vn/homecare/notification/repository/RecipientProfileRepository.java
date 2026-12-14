package vn.homecare.notification.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.notification.entity.RecipientProfile;

public interface RecipientProfileRepository extends JpaRepository<RecipientProfile, UUID> {

    List<RecipientProfile> findByActiveTrue();
}
