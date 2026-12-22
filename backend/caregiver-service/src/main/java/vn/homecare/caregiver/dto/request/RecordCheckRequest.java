package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RecordCheckRequest(
        @NotBlank String checkType, @NotBlank String result, Double score, String note) {}
