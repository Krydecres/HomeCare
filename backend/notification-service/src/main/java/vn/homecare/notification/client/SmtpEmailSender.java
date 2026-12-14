package vn.homecare.notification.client;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

/** E-mail over SMTP with Spring Mail (US-11-002). Configured by spring.mail.* (SMTP_HOST...). */
public class SmtpEmailSender implements EmailSender {

    private final JavaMailSender mailSender;
    private final String from;

    public SmtpEmailSender(JavaMailSender mailSender, String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void send(String to, String subject, String html, String unsubscribeUrl) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            if (unsubscribeUrl != null) {
                message.addHeader("List-Unsubscribe", "<" + unsubscribeUrl + ">");
            }
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("EMAIL_BUILD_FAILED", e);
        }
    }
}
