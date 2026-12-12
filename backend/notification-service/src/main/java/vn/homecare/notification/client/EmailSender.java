package vn.homecare.notification.client;

/** Transactional e-mail (US-11-002, NM-0280). */
public interface EmailSender {

    /**
     * @param to recipient address
     * @param subject plain subject
     * @param html HTML body (already escaped), Vietnamese template
     * @param unsubscribeUrl link for optional e-mails, null for mandatory ones (security, account)
     */
    void send(String to, String subject, String html, String unsubscribeUrl);
}
