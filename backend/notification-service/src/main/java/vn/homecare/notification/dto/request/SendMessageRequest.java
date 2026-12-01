package vn.homecare.notification.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * API-SV12-005 (US-11-003): text and/or a photo uploaded with API-SV12-011. Contact details in the text are masked
 * before saving.
 */
public record SendMessageRequest(
        @Size(max = 2000) String content,

        @Pattern(regexp = "chat/[0-9a-f-]{36}/[0-9a-f-]{36}\\.(jpg|png|webp)")
        String attachmentKey) {}
