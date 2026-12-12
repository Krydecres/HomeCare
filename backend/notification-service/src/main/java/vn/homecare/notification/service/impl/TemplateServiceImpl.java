package vn.homecare.notification.service.impl;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.notification.dto.request.UpsertNotificationTemplateRequest;
import vn.homecare.notification.dto.response.NotificationTemplateResponse;
import vn.homecare.notification.dto.response.RenderedTemplate;
import vn.homecare.notification.entity.DeliveryChannel;
import vn.homecare.notification.entity.NotificationTemplate;
import vn.homecare.notification.entity.NotificationType;
import vn.homecare.notification.mapper.NotificationMapper;
import vn.homecare.notification.repository.NotificationTemplateRepository;
import vn.homecare.notification.security.CurrentAccount;
import vn.homecare.notification.service.TemplateService;

@Service
public class TemplateServiceImpl implements TemplateService {

    static final String DEFAULT_LANGUAGE = "vi";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-zA-Z]{1,30})\\s*}}");

    private final NotificationTemplateRepository repository;
    private final NotificationMapper mapper;
    private final AuditEventRecorder audit;

    public TemplateServiceImpl(
            NotificationTemplateRepository repository, NotificationMapper mapper, AuditEventRecorder audit) {
        this.repository = repository;
        this.mapper = mapper;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationTemplateResponse> latest() {
        return repository.findLatest().stream()
                .map(t -> mapper.toTemplateResponse(t, null, null))
                .toList();
    }

    @Override
    @Transactional
    public NotificationTemplateResponse upsert(
            Jwt jwt, String templateCode, UpsertNotificationTemplateRequest request) {
        if (request.channel() == DeliveryChannel.WEBSOCKET || !isKnownCode(templateCode)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "TEMPLATE_CODE_UNKNOWN", "Mã mẫu hoặc kênh không được hỗ trợ.");
        }
        Map<String, String> sample = request.sampleVariables() == null ? Map.of() : request.sampleVariables();
        String previewTitle = fill(request.titleTemplate(), sample);
        String previewBody = fill(request.bodyTemplate(), sample);
        if (Boolean.TRUE.equals(request.previewOnly())) {
            return new NotificationTemplateResponse(
                    null,
                    templateCode,
                    request.channel().name(),
                    request.language(),
                    request.titleTemplate(),
                    request.bodyTemplate(),
                    0,
                    null,
                    previewTitle,
                    previewBody);
        }
        int next = repository
                        .findFirstByTemplateCodeAndChannelAndLanguageOrderByTemplateVersionDesc(
                                templateCode, request.channel(), request.language())
                        .map(NotificationTemplate::getTemplateVersion)
                        .orElse(0)
                + 1;
        NotificationTemplate saved = repository.save(new NotificationTemplate(
                templateCode,
                request.channel(),
                request.language(),
                request.titleTemplate(),
                request.bodyTemplate(),
                next,
                CurrentAccount.id(jwt)));
        audit.record(
                "NOTIFICATION_TEMPLATE_CHANGED", "NotificationTemplate", saved.getId(), templateCode + " v" + next);
        return mapper.toTemplateResponse(saved, previewTitle, previewBody);
    }

    @Override
    @Transactional(readOnly = true)
    public RenderedTemplate render(
            String templateCode, DeliveryChannel channel, String language, Map<String, String> vars) {
        DeliveryChannel lookup = channel == DeliveryChannel.WEBSOCKET ? DeliveryChannel.IN_APP : channel;
        String lang = language == null ? DEFAULT_LANGUAGE : language;
        NotificationTemplate template = repository
                .findFirstByTemplateCodeAndChannelAndLanguageOrderByTemplateVersionDesc(templateCode, lookup, lang)
                .or(() -> repository.findFirstByTemplateCodeAndChannelAndLanguageOrderByTemplateVersionDesc(
                        templateCode, lookup, DEFAULT_LANGUAGE))
                .orElse(null);
        Map<String, String> values = vars == null ? Map.of() : vars;
        if (template == null) {
            return new RenderedTemplate(templateCode, values.getOrDefault("body", templateCode));
        }
        return new RenderedTemplate(
                fill(template.getTitleTemplate(), values), fill(template.getBodyTemplate(), values));
    }

    /** Replaces {{name}}; unknown variables become empty text, never the raw placeholder. */
    static String fill(String template, Map<String, String> values) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String value = values.getOrDefault(matcher.group(1), "");
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static boolean isKnownCode(String code) {
        for (NotificationType type : NotificationType.values()) {
            if (type.name().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
