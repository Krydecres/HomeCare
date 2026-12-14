package vn.homecare.booking.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.CaregiverCancelShiftRequest;
import vn.homecare.booking.dto.request.ExtendShiftRequest;
import vn.homecare.booking.dto.request.ShiftSearchRequest;
import vn.homecare.booking.dto.response.InternalShiftResponse;
import vn.homecare.booking.dto.response.ShiftDetailResponse;
import vn.homecare.booking.dto.response.ShiftResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;

/** Caregiver shift schedule and shift details (US-05-007, US-07-002, API-SV08-009, API-SV08-010). */
public interface ShiftService {

    List<ShiftSummaryResponse> listMyShifts(Jwt jwt, ShiftSearchRequest request);

    ShiftDetailResponse getShiftDetail(Jwt jwt, UUID shiftId);

    ShiftResponse extendShift(Jwt jwt, UUID shiftId, ExtendShiftRequest request);

    ShiftResponse caregiverCancelShift(Jwt jwt, UUID shiftId, CaregiverCancelShiftRequest request);

    InternalShiftResponse getInternalShift(UUID shiftId);
}
