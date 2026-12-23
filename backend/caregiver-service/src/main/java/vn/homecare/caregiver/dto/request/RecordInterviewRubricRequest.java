package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record RecordInterviewRubricRequest(
        @Min(1) @Max(5) int communicationScore,
        @Min(1) @Max(5) int ethicsScore,
        @Min(1) @Max(5) int scenarioScore,
        @Min(1) @Max(5) int professionalSkillScore,
        @NotBlank String outcome,
        String note) {}
