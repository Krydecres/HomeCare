package vn.homecare.report.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * API-SV15-001 (US-13-001): KPIs of the period, a daily series and a breakdown by ward. Built from events, so it is
 * at most a few seconds behind the source services (AC: ≤ 5 minutes).
 *
 * @param cancellationRate cancelled / created bookings, 0..1
 * @param fillRate 1 − unfilled / created bookings, 0..1
 * @param revenueVnd successful payments minus refunds, VND (long, never double – R-18)
 */
public record AdminDashboardResponse(
        LocalDate from,
        LocalDate to,
        long bookingsCreated,
        long bookingsConfirmed,
        long bookingsCancelled,
        long shiftsCompleted,
        long shiftsUnfilled,
        double cancellationRate,
        double fillRate,
        long revenueVnd,
        long sosRaised,
        long accountsRegistered,
        long activeCaregivers,
        List<DashboardPoint> series,
        List<WardBreakdown> byWard,
        Instant generatedAt) {

    /** One day of the series chart. */
    public record DashboardPoint(LocalDate date, long bookingsCreated, long shiftsCompleted, long revenueVnd) {}

    /** One ward of the breakdown table / map. */
    public record WardBreakdown(String wardCode, long bookingsCreated, long shiftsUnfilled, long activeCaregivers) {}
}
