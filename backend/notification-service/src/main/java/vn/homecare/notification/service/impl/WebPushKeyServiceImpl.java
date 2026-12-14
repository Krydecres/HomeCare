package vn.homecare.notification.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.notification.client.VapidWebPushSender;
import vn.homecare.notification.client.WebPushSender.VapidKeys;
import vn.homecare.notification.config.NotificationProperties;
import vn.homecare.notification.dto.response.WebPushKeyResponse;
import vn.homecare.notification.entity.VapidKeyPair;
import vn.homecare.notification.repository.VapidKeyPairRepository;
import vn.homecare.notification.service.WebPushKeyService;

@Service
public class WebPushKeyServiceImpl implements WebPushKeyService {

    private static final Logger log = LoggerFactory.getLogger(WebPushKeyServiceImpl.class);

    private final VapidKeyPairRepository repository;
    private final NotificationProperties properties;
    private volatile VapidKeys cached;

    public WebPushKeyServiceImpl(VapidKeyPairRepository repository, NotificationProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    @Override
    @Transactional
    public VapidKeys keys() {
        VapidKeys keys = cached;
        if (keys != null) {
            return keys;
        }
        NotificationProperties.Vapid vapid = properties.vapid();
        if (vapid.publicKey() != null && !vapid.publicKey().isBlank()) {
            keys = new VapidKeys(vapid.publicKey(), vapid.privateKey(), vapid.subject());
        } else {
            keys = repository
                    .findFirstByOrderByCreatedAtAsc()
                    .map(pair -> new VapidKeys(pair.getPublicKey(), pair.getPrivateKey(), vapid.subject()))
                    .orElseGet(() -> {
                        VapidKeys generated = VapidWebPushSender.generateKeys(vapid.subject());
                        repository.save(new VapidKeyPair(generated.publicKey(), generated.privateKey()));
                        log.info("Generated a VAPID key pair for Web Push (no WEB_PUSH_VAPID_* env set)");
                        return generated;
                    });
        }
        cached = keys;
        return keys;
    }

    @Override
    @Transactional
    public WebPushKeyResponse publicKey() {
        return new WebPushKeyResponse(keys().publicKey());
    }
}
