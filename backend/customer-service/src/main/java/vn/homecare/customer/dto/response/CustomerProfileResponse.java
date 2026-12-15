package vn.homecare.customer.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Customer profile response (API-SV05-001, API-SV05-002, US-02-001). */
public record CustomerProfileResponse(
        UUID id,
        UUID accountId,
        String fullName,
        LocalDate dateOfBirth,
        String phoneMasked,
        String preferredLanguage,
        Instant createdAt) {}
