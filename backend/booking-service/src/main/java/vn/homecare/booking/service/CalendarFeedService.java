package vn.homecare.booking.service;

import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.response.CalendarFeedTokenResponse;

/** Manages revocable iCalendar (.ics) tokens and privacy-preserving calendar feeds (US-07-007, API-SV08-013). */
public interface CalendarFeedService {

    CalendarFeedTokenResponse createOrRotateToken(Jwt jwt);

    void revokeMyTokens(Jwt jwt);

    String renderIcsFeed(String rawToken);
}
