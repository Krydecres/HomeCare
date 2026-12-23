package vn.homecare.caregiver.service;

import java.util.UUID;
import java.util.List;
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

    LeaveRequestResponse requestLeave(UUID accountId, CreateLeaveRequest request);

    WorkAreaResponse updateWorkArea(UUID accountId, UpdateWorkAreaRequest request);

    WorkAreaResponse getWorkArea(UUID accountId);

    UrgentAvailabilityResponse updateUrgent(UUID accountId, UpdateUrgentAvailabilityRequest request);

    UrgentAvailabilityResponse heartbeatUrgent(UUID accountId, UpdateUrgentAvailabilityRequest request);
}
