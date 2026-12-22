package vn.homecare.booking.dto.response;

import java.util.List;

/** Options presented to the customer when no matching caregiver is available (API-SV08-021, WF-C-16). */
public record NoMatchOptionsResponse(
        List<AlternativeSlotResponse> alternatives,
        boolean canJoinWaitlist,
        String dispatchPhone,
        String serviceAreaHint) {}
