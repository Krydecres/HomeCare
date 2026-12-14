package vn.homecare.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Update customer profile (API-SV05-002, US-02-001). */
public record UpdateCustomerProfileRequest(
        @NotBlank @Size(max = 100) String fullName,
        @Past LocalDate dateOfBirth,
        @Size(max = 20) String phone,
        @Size(max = 50) String preferredLanguage) {}
