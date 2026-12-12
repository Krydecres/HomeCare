package vn.homecare.notification.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.homecare.common.security.PiiMasker;

/** Dev/demo e-mail sender when no SMTP_HOST is set: logs subject and masked recipient only (R-17). */
public class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void send(String to, String subject, String html, String unsubscribeUrl) {
        log.info("[MOCK EMAIL] to {}: {}", PiiMasker.maskEmail(to), subject);
    }
}
