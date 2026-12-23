package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record UpdateCaregiverProfileRequest(
        @NotBlank String fullName,
        @NotNull LocalDate dateOfBirth,
        String gender,
        String title,
        String portraitKey,
        @NotBlank String caregiverType,
        List<String> skills,
        List<String> languages,
        List<WorkHistoryItem> workHistory) {
    public record WorkHistoryItem(
            @NotBlank String organization,
            String department,
            String position,
            @NotNull LocalDate fromDate,
            LocalDate toDate,
            String referenceOneName,
            String referenceOnePhone,
            String referenceOneTitle,
            String referenceTwoName,
            String referenceTwoPhone,
            String referenceTwoTitle) {}
}
