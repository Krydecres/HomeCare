package vn.homecare.notification.dto.response;

/** Chat text after masking contact details, and whether anything was hidden (US-11-003). */
public record MaskResult(String text, boolean masked) {}
