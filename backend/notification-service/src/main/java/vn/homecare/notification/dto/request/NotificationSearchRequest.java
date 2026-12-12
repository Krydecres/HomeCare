package vn.homecare.notification.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** API-SV12-001 query (US-11-001): only unread, page/size (R-19). */
public record NotificationSearchRequest(
        Boolean unreadOnly,
        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size) {

    public int pageOrDefault() {
        return page == null ? 0 : page;
    }

    public int sizeOrDefault() {
        return size == null ? 20 : size;
    }
}
