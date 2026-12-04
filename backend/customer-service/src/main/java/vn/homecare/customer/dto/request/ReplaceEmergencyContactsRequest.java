package vn.homecare.customer.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Replace prioritized emergency contacts (API-SV05-010, US-02-004). */
public record ReplaceEmergencyContactsRequest(
        @NotEmpty @Valid List<EmergencyContactItem> contacts) {

    public record EmergencyContactItem(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(max = 30) String relationship,
            @NotBlank @Size(max = 20) String phone,
            @Size(max = 10) String provinceCode,
            @Min(1) short priority,
            Boolean hasHouseKey) {}
}
