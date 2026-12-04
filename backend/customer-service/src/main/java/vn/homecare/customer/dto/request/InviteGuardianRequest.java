package vn.homecare.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Invite a family member to co-manage a care recipient (API-SV05-011, US-02-006). */
public record InviteGuardianRequest(
        @NotBlank @Size(max = 20) String phone,
        @NotBlank @Pattern(regexp = "OWNER|MANAGER|VIEWER") String guardianRole,
        Boolean notifyShifts) {}
