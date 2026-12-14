package vn.homecare.notification.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.homecare.notification.entity.DeliveryChannel;
import vn.homecare.notification.entity.NotificationTemplate;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, UUID> {

    Optional<NotificationTemplate> findFirstByTemplateCodeAndChannelAndLanguageOrderByTemplateVersionDesc(
            String templateCode, DeliveryChannel channel, String language);

    /** Latest version of every (code, channel, language). */
    @Query("""
            SELECT t FROM NotificationTemplate t
            WHERE t.templateVersion = (SELECT MAX(x.templateVersion) FROM NotificationTemplate x
                                       WHERE x.templateCode = t.templateCode AND x.channel = t.channel
                                         AND x.language = t.language)
            ORDER BY t.templateCode, t.channel, t.language
            """)
    List<NotificationTemplate> findLatest();
}
