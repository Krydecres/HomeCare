package vn.homecare.booking.dto.request;

/** Soft search criteria relaxation request when initial matching finds no caregiver (API-SV08-023, WF-C-16). */
public record RelaxedSearchRequest(Boolean relaxGenderPreference, Boolean acceptNewCaregivers) {}
