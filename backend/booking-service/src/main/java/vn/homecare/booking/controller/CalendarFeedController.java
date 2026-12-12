package vn.homecare.booking.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.booking.dto.response.CalendarFeedTokenResponse;
import vn.homecare.booking.service.CalendarFeedService;

/**
 * Caregiver secret iCalendar (.ics) feed and token management endpoints (API-SV08-013, US-07-007).
 */
@RestController
@RequestMapping("/api/v1/calendar-feeds")
public class CalendarFeedController {

    private final CalendarFeedService calendarFeedService;

    public CalendarFeedController(CalendarFeedService calendarFeedService) {
        this.calendarFeedService = calendarFeedService;
    }

    @GetMapping(value = "/{token}.ics", produces = "text/calendar;charset=UTF-8")
    @PreAuthorize("permitAll()")
    public ResponseEntity<String> getCalendarFeed(@PathVariable String token) {
        String ics = calendarFeedService.renderIcsFeed(token);
        return ResponseEntity.ok()
                .header("Content-Type", "text/calendar; charset=utf-8")
                .body(ics);
    }

    @PostMapping("/tokens")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CAREGIVER')")
    public CalendarFeedTokenResponse createOrRotateToken(@AuthenticationPrincipal Jwt jwt) {
        return calendarFeedService.createOrRotateToken(jwt);
    }

    @DeleteMapping("/tokens")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('CAREGIVER')")
    public void revokeMyTokens(@AuthenticationPrincipal Jwt jwt) {
        calendarFeedService.revokeMyTokens(jwt);
    }
}
