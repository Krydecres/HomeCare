package vn.homecare.report.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * API-SV15-002 (US-13-002): heat map of unmet demand vs. active caregivers per ward, the ward × service × time slot
 * table and suggested actions.
 *
 * @param suggestions codes the web translates: {@code RAISE_HARD_SHIFT_BONUS}, {@code BROADCAST_RECRUITMENT}
 */
public record StaffingGapReportResponse(
        LocalDate from, LocalDate to, List<GapHeatCell> heatmap, List<GapRow> rows, List<GapSuggestion> suggestions) {

    /** Ward-level cell of the heat map; {@code gapRate} = unfilled / requested (0..1). */
    public record GapHeatCell(
            String wardCode, long requestedShifts, long unfilledShifts, long activeCaregivers, double gapRate) {}

    /** One row of the ward × service × time slot table. */
    public record GapRow(
            String wardCode,
            UUID careServiceId,
            String timeSlot,
            long requestedShifts,
            long unfilledShifts,
            long waitingCount,
            double gapRate) {}

    /** Suggested action for a ward/slot over the alert threshold. */
    public record GapSuggestion(String code, String wardCode, String timeSlot) {}
}
