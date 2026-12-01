package vn.homecare.notification.dto.response;

/** Title and body of a template after replacing {{variables}} (US-11-005). */
public record RenderedTemplate(String title, String body) {}
