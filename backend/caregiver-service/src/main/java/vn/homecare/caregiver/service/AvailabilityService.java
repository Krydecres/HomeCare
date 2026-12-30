package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.CreateAvailabilityExceptionRequest;
import vn.homecare.caregiver.dto.request.CreateLeaveRequest;
import vn.homecare.caregiver.dto.request.UpdateUrgentAvailabilityRequest;
import vn.homecare.caregiver.dto.request.UpdateWeeklyAvailabilityRequest;
import vn.homecare.caregiver.dto.request.UpdateWorkAreaRequest;
import vn.homecare.caregiver.dto.response.AvailabilityExceptionResponse;
import vn.homecare.caregiver.dto.response.AvailabilityResponse;
import vn.homecare.caregiver.dto.response.LeaveRequestResponse;
import vn.homecare.caregiver.dto.response.UrgentAvailabilityResponse;
import vn.homecare.caregiver.dto.response.WorkAreaResponse;

public interface AvailabilityService {
    AvailabilityResponse updateWeekly(UUID accountId, UpdateWeeklyAvailabilityRequest request);

    AvailabilityResponse getWeekly(UUID accountId);

    AvailabilityExceptionResponse createException(UUID accountId, CreateAvailabilityExceptionRequest request);

    List<AvailabilityExceptionResponse> getExceptions(UUID accountId);

    LeaveRequestResponse requestLeave(UUID accountId, String accessToken, CreateLeaveRequest request);

    WorkAreaResponse updateWorkArea(UUID accountId, UpdateWorkAreaRequest request);

    WorkAreaResponse getWorkArea(UUID accountId);

    List<UUID> eligibleServiceIds(UUID accountId, List<UUID> serviceIds);

    UrgentAvailabilityResponse updateUrgent(UUID accountId, UpdateUrgentAvailabilityRequest request);

    UrgentAvailabilityResponse heartbeatUrgent(UUID accountId, UpdateUrgentAvailabilityRequest request);

    void disableUrgentForShiftStart(UUID caregiverId);

    int purgeExpiredUrgentLocations(java.time.Instant cutoff);
}
