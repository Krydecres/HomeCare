package vn.homecare.notification.service;

import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.notification.dto.request.CreateBroadcastRequest;
import vn.homecare.notification.dto.response.BroadcastResponse;

/** Mass notifications by role / ward / service, scheduled, previewed and rate-limited (US-13-007). */
public interface BroadcastService {

    BroadcastResponse create(Jwt jwt, CreateBroadcastRequest request);

    Page<BroadcastResponse> list(int page, int size);

    /** Sends scheduled broadcasts whose time has come. */
    int sendDue();
}
