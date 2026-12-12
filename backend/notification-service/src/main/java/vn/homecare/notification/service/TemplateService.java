package vn.homecare.notification.service;

import java.util.List;
import java.util.Map;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.notification.dto.request.UpsertNotificationTemplateRequest;
import vn.homecare.notification.dto.response.NotificationTemplateResponse;
import vn.homecare.notification.dto.response.RenderedTemplate;
import vn.homecare.notification.entity.DeliveryChannel;

/** Versioned templates per event code, channel and language with {{variables}} (US-11-005). */
public interface TemplateService {

    List<NotificationTemplateResponse> latest();

    NotificationTemplateResponse upsert(Jwt jwt, String templateCode, UpsertNotificationTemplateRequest request);

    /** Latest version for the language, falling back to Vietnamese, then to the code itself. */
    RenderedTemplate render(String templateCode, DeliveryChannel channel, String language, Map<String, String> vars);
}
