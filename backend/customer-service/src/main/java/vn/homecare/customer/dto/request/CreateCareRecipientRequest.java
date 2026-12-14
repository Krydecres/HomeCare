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

/** Create a care recipient profile: elderly, patient, newborn, or postpartum mother (API-SV05-004, US-02-001, 011). */
public record CreateCareRecipientRequest(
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
        UUID motherRecipientId,
        Map<String, Object> newbornDetails,
        @Size(max = 10) String wardCode) {}
