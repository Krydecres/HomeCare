package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.Positive;

/** Request payout withdrawal from available caregiver wallet balance (API-SV11-011, US-10-006). */
public record CreatePayoutRequest(@Positive long amountVnd) {}
