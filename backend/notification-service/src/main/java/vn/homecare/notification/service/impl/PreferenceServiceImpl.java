package vn.homecare.notification.service.impl;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.notification.dto.request.UpdateNotificationPreferencesRequest;
import vn.homecare.notification.dto.response.NotificationPreferencesResponse;
import vn.homecare.notification.dto.response.NotificationPreferencesResponse.PreferenceItem;
import vn.homecare.notification.entity.NotificationPreference;
import vn.homecare.notification.entity.NotificationType;
import vn.homecare.notification.repository.NotificationPreferenceRepository;
import vn.homecare.notification.security.CurrentAccount;
import vn.homecare.notification.service.PreferenceService;

@Service
public class PreferenceServiceImpl implements PreferenceService {

    private final NotificationPreferenceRepository repository;

    public PreferenceServiceImpl(NotificationPreferenceRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationPreferencesResponse get(Jwt jwt) {
        return response(CurrentAccount.id(jwt));
    }

    @Override
    @Transactional
    public NotificationPreferencesResponse update(Jwt jwt, UpdateNotificationPreferencesRequest request) {
        UUID accountId = CurrentAccount.id(jwt);
        for (Map.Entry<NotificationType, Boolean> entry : request.preferences().entrySet()) {
            NotificationType type = entry.getKey();
            boolean enabled = !Boolean.FALSE.equals(entry.getValue());
            if (type == null) {
                continue;
            }
            if (type.mandatory() && !enabled) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "CANNOT_DISABLE_SAFETY",
                        "Không thể tắt thông báo khẩn cấp và an toàn.");
            }
            repository
                    .findByAccountIdAndType(accountId, type)
                    .ifPresentOrElse(
                            p -> p.setEnabled(enabled),
                            () -> repository.save(new NotificationPreference(accountId, type, enabled)));
        }
        return response(accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEnabled(UUID accountId, NotificationType type) {
        return type.mandatory()
                || repository
                        .findByAccountIdAndType(accountId, type)
                        .map(NotificationPreference::isEnabled)
                        .orElse(true);
    }

    private NotificationPreferencesResponse response(UUID accountId) {
        Map<NotificationType, Boolean> saved = new EnumMap<>(NotificationType.class);
        repository.findByAccountId(accountId).forEach(p -> saved.put(p.getType(), p.isEnabled()));
        return new NotificationPreferencesResponse(Arrays.stream(NotificationType.values())
                .map(t -> new PreferenceItem(t.name(), t.mandatory() || saved.getOrDefault(t, true), t.mandatory()))
                .toList());
    }
}
