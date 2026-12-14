package vn.homecare.booking.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.booking.dto.response.CalendarFeedTokenResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.CalendarFeedToken;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.CalendarFeedTokenRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.CalendarFeedService;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;

/**
 * Generates revocable SHA-256 feed tokens and renders privacy-safe iCalendar feeds (US-07-007, API-SV08-013).
 * Only service type + ward code are included (no recipient name or home address, R-35).
 */
@Service
public class CalendarFeedServiceImpl implements CalendarFeedService {

    private static final DateTimeFormatter ICS_UTC_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final Set<ShiftStatus> ACTIVE_CALENDAR_STATUSES =
            Set.of(ShiftStatus.SCHEDULED, ShiftStatus.ASSIGNED, ShiftStatus.EN_ROUTE, ShiftStatus.CHECKED_IN);

    private final SecureRandom secureRandom = new SecureRandom();
    private final CalendarFeedTokenRepository tokenRepository;
    private final ShiftRepository shiftRepository;
    private final BookingRepository bookingRepository;
    private final Clock clock;

    public CalendarFeedServiceImpl(
            CalendarFeedTokenRepository tokenRepository,
            ShiftRepository shiftRepository,
            BookingRepository bookingRepository,
            Clock clock) {
        this.tokenRepository = tokenRepository;
        this.shiftRepository = shiftRepository;
        this.bookingRepository = bookingRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public CalendarFeedTokenResponse createOrRotateToken(Jwt jwt) {
        UUID caregiverId = BookingActor.accountId(jwt);
        Instant now = Instant.now(clock);
        List<CalendarFeedToken> active = tokenRepository.findByCaregiverIdAndRevokedAtIsNull(caregiverId);
        for (CalendarFeedToken existing : active) {
            existing.revoke(now);
        }
        if (!active.isEmpty()) {
            tokenRepository.saveAll(active);
        }

        byte[] rawBytes = new byte[32];
        secureRandom.nextBytes(rawBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);
        String tokenHash = sha256Hex(rawToken);

        CalendarFeedToken created =
                tokenRepository.save(new CalendarFeedToken(UuidV7.next(now), caregiverId, tokenHash));
        return new CalendarFeedTokenResponse(created.getId(), "/api/v1/calendar-feeds/" + rawToken + ".ics", now, null);
    }

    @Override
    @Transactional
    public void revokeMyTokens(Jwt jwt) {
        UUID caregiverId = BookingActor.accountId(jwt);
        Instant now = Instant.now(clock);
        List<CalendarFeedToken> active = tokenRepository.findByCaregiverIdAndRevokedAtIsNull(caregiverId);
        for (CalendarFeedToken token : active) {
            token.revoke(now);
        }
        tokenRepository.saveAll(active);
    }

    @Override
    @Transactional(readOnly = true)
    public String renderIcsFeed(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "TOKEN_REVOKED", "Liên kết lịch không hợp lệ.");
        }
        CalendarFeedToken token = tokenRepository
                .findByTokenHash(sha256Hex(rawToken.trim()))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNAUTHORIZED, "TOKEN_REVOKED", "Liên kết lịch không tồn tại hoặc đã bị thu hồi."));
        if (token.isRevoked()) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "TOKEN_REVOKED", "Liên kết lịch đã bị thu hồi.");
        }

        Instant from = Instant.now(clock).minus(1, ChronoUnit.DAYS);
        Instant to = Instant.parse("2100-01-01T00:00:00Z");
        List<Shift> shifts = shiftRepository.searchCaregiverShifts(
                token.getCaregiverId(), from, to, false, ACTIVE_CALENDAR_STATUSES);
        Map<UUID, Booking> bookings =
                bookingRepository
                        .findAllById(shifts.stream().map(Shift::getBookingId).collect(Collectors.toSet()))
                        .stream()
                        .collect(Collectors.toMap(Booking::getId, b -> b));

        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\n");
        sb.append("VERSION:2.0\r\n");
        sb.append("PRODID:-//HomeCare//Booking Calendar Feed//VI\r\n");
        sb.append("CALSCALE:GREGORIAN\r\n");
        for (Shift s : shifts) {
            Booking b = bookings.get(s.getBookingId());
            String bookingType = b != null ? b.getBookingType().name() : "CARE";
            String wardCode = b != null ? b.getWardCode() : "";
            sb.append("BEGIN:VEVENT\r\n");
            sb.append("UID:").append(s.getId()).append("@homecare.vn\r\n");
            sb.append("DTSTAMP:")
                    .append(ICS_UTC_FORMATTER.format(Instant.now(clock)))
                    .append("\r\n");
            sb.append("DTSTART:")
                    .append(ICS_UTC_FORMATTER.format(s.getStartAt()))
                    .append("\r\n");
            sb.append("DTEND:").append(ICS_UTC_FORMATTER.format(s.getEndAt())).append("\r\n");
            sb.append("SUMMARY:HomeCare ")
                    .append(s.getShiftCode())
                    .append(" (")
                    .append(bookingType)
                    .append(")\r\n");
            sb.append("LOCATION:Phuong ").append(wardCode).append("\r\n");
            sb.append("END:VEVENT\r\n");
        }
        sb.append("END:VCALENDAR\r\n");
        return sb.toString();
    }

    static String sha256Hex(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
