package vn.homecare.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Update a care address or hospital ward/bed transfer (API-SV05-009, US-02-003, US-02-012). */
public record UpdateCareAddressRequest(
        @NotBlank @Pattern(regexp = "HOME|HOSPITAL") String locationType,
        @Size(max = 10) String provinceCode,
        @Size(max = 100) String provinceName,
        @NotBlank @Size(max = 10) String wardCode,
        @Size(max = 100) String wardName,
        @Size(max = 255) String addressLine,
        Double latitude,
        Double longitude,
        @Size(max = 500) String entranceNotes,
        Boolean hasPets,
        Boolean hasIndoorCamera,
        Boolean hasCohabitants,
        UUID hospitalId,
        @Size(max = 100) String department,
        @Size(max = 20) String floor,
        @Size(max = 20) String room,
        @Size(max = 20) String bed,
        @Size(max = 1000) String accessNotes,
        Boolean requiresWardRegistration,
        Boolean defaultAddress) {}
