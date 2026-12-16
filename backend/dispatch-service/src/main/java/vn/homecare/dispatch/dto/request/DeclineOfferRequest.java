package vn.homecare.dispatch.dto.request;

import jakarta.validation.constraints.NotBlank;

public record DeclineOfferRequest(@NotBlank String reason) {}
