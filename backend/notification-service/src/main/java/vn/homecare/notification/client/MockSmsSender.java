package vn.homecare.notification.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.homecare.common.security.PiiMasker;

/** Mock SMS (NM-0114): logs the message with the phone masked instead of sending it. */
public class MockSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(MockSmsSender.class);

    @Override
    public void send(String phone, String text) {
        log.info("[MOCK SMS] to {}: {}", PiiMasker.maskPhone(phone), text);
    }
}
