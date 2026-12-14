package vn.homecare.common.security;

/**
 * Masks personal data before it is written to logs or audit text (R-17: không log dữ liệu cá nhân). Example: {@code
 * maskPhone("0912345678")} returns {@code "091*****78"}.
 */
public final class PiiMasker {

    private static final java.util.regex.Pattern EMAIL =
            java.util.regex.Pattern.compile("([A-Za-z0-9])[A-Za-z0-9._%+-]*(@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})");
    /** VN mobile (0xx / +84 / 84, optional separators) – keeps first 3 and last 2 digits. */
    private static final java.util.regex.Pattern PHONE = java.util.regex.Pattern.compile(
            "(?<![\\d])((?:\\+?84[\\s.-]?|0)\\d{2})\\d[\\s.-]?\\d{3}[\\s.-]?\\d(\\d{2})(?![\\d])");
    /** CCCD (12 digits) and other long digit runs such as bank accounts (≥ 9 digits) – keeps last 3 digits. */
    private static final java.util.regex.Pattern LONG_NUMBER =
            java.util.regex.Pattern.compile("(?<![\\d])\\d{6,}(\\d{3})(?![\\d])");

    private PiiMasker() {}

    /**
     * Masks every e-mail, Vietnamese phone number and long number (CCCD, bank account) inside free text – used by the
     * shared log converter so a mistaken {@code log.info("... {}", phone)} never leaks personal data (US-14-006).
     */
    public static String maskText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String masked = EMAIL.matcher(text).replaceAll("$1***$2");
        masked = PHONE.matcher(masked).replaceAll("$1*****$2");
        return LONG_NUMBER.matcher(masked).replaceAll("******$1");
    }

    public static String maskPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("\\s", "");
        if (digits.length() <= 5) {
            return "*".repeat(digits.length());
        }
        return digits.substring(0, 3) + "*".repeat(digits.length() - 5) + digits.substring(digits.length() - 2);
    }

    public static String maskEmail(String email) {
        if (email == null) {
            return null;
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
