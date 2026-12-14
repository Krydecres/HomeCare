package vn.homecare.identity.service.impl;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.identity.dto.response.AccountContactResponse;
import vn.homecare.identity.dto.response.WebPushTargetResponse;
import vn.homecare.identity.entity.Account;
import vn.homecare.identity.entity.AccountStatus;
import vn.homecare.identity.repository.AccountRepository;
import vn.homecare.identity.repository.WebPushSubscriptionRepository;
import vn.homecare.identity.service.NotificationContactService;

/**
 * Contact data for notification delivery. A deleted account has no contact and no subscription (US-14-003); a locked
 * account still gets security e-mails (ACCOUNT_LOCKED).
 */
@Service
public class NotificationContactServiceImpl implements NotificationContactService {

    private final AccountRepository accounts;
    private final WebPushSubscriptionRepository subscriptions;

    public NotificationContactServiceImpl(AccountRepository accounts, WebPushSubscriptionRepository subscriptions) {
        this.accounts = accounts;
        this.subscriptions = subscriptions;
    }

    @Override
    @Transactional(readOnly = true)
    public AccountContactResponse contact(UUID accountId) {
        Account account = accounts.findById(accountId)
                .filter(a -> a.getStatus() != AccountStatus.DELETED)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Không tìm thấy tài khoản."));
        return new AccountContactResponse(
                account.getId(), account.getDisplayName(), account.getEmail(), account.getPhone(), "vi");
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebPushTargetResponse> webPushTargets(UUID accountId) {
        return subscriptions.findByAccountId(accountId).stream()
                .map(s -> new WebPushTargetResponse(s.getId(), s.getEndpoint(), s.getP256dh(), s.getAuthSecret()))
                .toList();
    }

    @Override
    @Transactional
    public void removeExpiredSubscription(UUID subscriptionId) {
        subscriptions.findById(subscriptionId).ifPresent(subscriptions::delete);
    }
}
