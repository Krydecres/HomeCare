package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Masked bank account details (only last 4 digits exposed; API-SV11-010, US-10-005). */
public record BankAccountResponse(
        UUID id,
        String ownerType,
        String bankCode,
        String maskedAccountNumber,
        String holderName,
        boolean verified,
        Instant updatedAt) {}
