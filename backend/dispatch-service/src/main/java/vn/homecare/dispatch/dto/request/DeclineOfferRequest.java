package vn.homecare.dispatch.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record DeclineOfferRequest(
        @NotBlank @Pattern(regexp = "BUSY|TOO_FAR|OUTSIDE_EXPERTISE|SAFETY|INFECTIOUS_RISK")
        String reason) {}
