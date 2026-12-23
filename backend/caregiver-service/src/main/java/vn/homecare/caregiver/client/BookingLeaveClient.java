package vn.homecare.caregiver.client;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import vn.homecare.caregiver.dto.request.CaregiverCancelShiftRequest;
import vn.homecare.caregiver.dto.response.ShiftSummaryResponse;

/** Existing booking API-SV08-009 and API-SV08-012 with the authenticated caregiver token. */
@HttpExchange("/api/v1/shifts")
public interface BookingLeaveClient {
    @GetExchange("/me")
    List<ShiftSummaryResponse> listMyShifts(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestParam Instant from,
            @RequestParam Instant to);

    @PostExchange("/{id}/caregiver-cancellation")
    void cancelShift(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @PathVariable UUID id,
            @RequestBody CaregiverCancelShiftRequest request);
}
