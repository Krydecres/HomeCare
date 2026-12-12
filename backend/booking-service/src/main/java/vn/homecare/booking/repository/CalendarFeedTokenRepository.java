package vn.homecare.booking.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.booking.entity.CalendarFeedToken;

public interface CalendarFeedTokenRepository extends JpaRepository<CalendarFeedToken, UUID> {

    Optional<CalendarFeedToken> findByTokenHash(String tokenHash);

    List<CalendarFeedToken> findByCaregiverIdAndRevokedAtIsNull(UUID caregiverId);
}
