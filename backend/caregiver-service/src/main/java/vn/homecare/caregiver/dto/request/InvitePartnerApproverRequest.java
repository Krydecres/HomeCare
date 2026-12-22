package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record InvitePartnerApproverRequest(
        @NotBlank @Email String email, @NotBlank String fullName, UUID accountId) {}
