package vn.homecare.caregiver.dto.request;

/** Local DTO matching booking-service API-SV08-012. */
public record CaregiverCancelShiftRequest(String reason, Boolean emergency) {}
