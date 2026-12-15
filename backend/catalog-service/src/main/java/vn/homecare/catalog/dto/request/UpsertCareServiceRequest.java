package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Create or update a care service and its competency rules (API-SV07-003, API-SV07-004, US-04-001). */
public record UpsertCareServiceRequest(
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 150) String name,

        @NotBlank @Pattern(regexp = "ELDERLY|PATIENT|MOTHER_BABY|HOSPITAL_SITTING|REHABILITATION|PALLIATIVE")
        String category,

        boolean requiresMedical,
        @NotBlank @Pattern(regexp = "CARE_WORKER|NURSE") String staffType,
        @NotBlank @Pattern(regexp = "C[1-5]") String minLevel,
        List<String> requiredSkills,
        List<String> includedTasks,
        List<String> excludedTasks,
        @NotBlank @Size(max = 30) String suppliesPreparedBy,
        @Min(1) @Max(24) int minDurationHours,
        @Min(1) @Max(2) int requiredStaffCount,
        boolean requiresPrescription,
        List<String> allowedWardCodes,
        @Size(max = 2000) String description,
        boolean visible) {}
