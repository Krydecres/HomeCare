package vn.homecare.notification.service.impl;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import vn.homecare.notification.dto.response.MaskResult;
import vn.homecare.notification.service.MessageMaskingService;

/**
 * Regex masking of contact details in chat (US-11-003): e-mail, links/domains, Vietnamese phone numbers (also written
 * with spaces, dots or dashes, +84), and long digit runs such as bank account numbers. Each match becomes
 * {@value #MASK}.
 */
@Service
public class MessageMaskingServiceImpl implements MessageMaskingService {

    static final String MASK = "[đã ẩn]";

    private static final List<Pattern> PATTERNS = List.of(
            // e-mail
            Pattern.compile("[A-Za-z0-9._%+-]+\\s*(@|\\(at\\)|\\[at\\])\\s*[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"),
            // links and bare domains (zalo.me/..., facebook.com/..., www.x.vn)
            Pattern.compile("(?i)\\b(https?://|www\\.)\\S+"),
            Pattern.compile("(?i)\\b[a-z0-9-]+\\.(com|vn|net|org|me|io|info|link|ly)(/\\S*)?\\b"),
            // Vietnamese phone numbers: 0xx / +84 / 84, separators allowed between digits
            Pattern.compile("(?<![\\d])(\\+?84|0)([\\s.\\-]?\\d){8,10}(?![\\d])"),
            // any other run of 8+ digits (bank account, card), separators allowed
            Pattern.compile("(?<![\\d])\\d([\\s.\\-]?\\d){7,}(?![\\d])"));

    @Override
    public MaskResult mask(String text) {
        if (text == null || text.isBlank()) {
            return new MaskResult(text, false);
        }
        String result = text;
        boolean masked = false;
        for (Pattern pattern : PATTERNS) {
            Matcher matcher = pattern.matcher(result);
            if (matcher.find()) {
                masked = true;
                result = matcher.replaceAll(Matcher.quoteReplacement(MASK));
            }
        }
        return new MaskResult(result, masked);
    }
}
