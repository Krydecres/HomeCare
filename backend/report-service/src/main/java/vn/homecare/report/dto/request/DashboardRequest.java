package vn.homecare.report.dto.request;

import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.UUID;

/**
 * API-SV15-001 filters (US-13-001): date range (Viet Nam calendar days, default last 30 days), ward and service. The
 * pilot runs in one province (Gia Lai), so "tỉnh/thành" is the ward filter.
 */
public record DashboardRequest(
        LocalDate from,
        LocalDate to,
        @Pattern(regexp = "[A-Za-z0-9_-]{1,10}") String wardCode,
        UUID careServiceId) {}
