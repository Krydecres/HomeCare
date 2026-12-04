package vn.homecare.customer.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Update care recipient profile, livesAlone, dependencyLevel, and emergency hospital/BHYT (API-SV05-006). */
public record UpdateCareRecipientRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotNull @PastOrPresent LocalDate dateOfBirth,
        @NotBlank @Pattern(regexp = "MALE|FEMALE|OTHER") String gender,
        @NotBlank @Size(max = 30) String relationship,

        @Pattern(regexp = "ELDERLY|PATIENT|NEWBORN|POSTPARTUM_MOTHER")
        String recipientType,

        @NotBlank @Pattern(regexp = "SELF_SUFFICIENT|ASSISTED|BEDRIDDEN")
        String mobilityLevel,

        @NotBlank @Pattern(regexp = "ALERT|IMPAIRED|DEMENTIA")
        String cognitiveStatus,

        @Pattern(regexp = "INDEPENDENT|PARTIAL|FULL") String dependencyLevel,
        Boolean livesAlone,
        @DecimalMin("0.5") BigDecimal weightKg,
        @Min(30) @Max(250) Short heightCm,
        @Size(max = 50) String preferredLanguage,
        @Size(max = 500) String hobbies,
        @Size(max = 255) String avatarKey,
        UUID elderAccountId,
        UUID motherRecipientId,
        Map<String, Object> newbornDetails,
        @Size(max = 10) String bloodType,
        @Size(max = 150) String preferredHospitalName,
        @Size(max = 255) String preferredHospitalAddress,
        @Size(max = 30) String bhytNumber) {}
