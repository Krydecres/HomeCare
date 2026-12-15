package vn.homecare.customer.dto.response;

import java.util.UUID;

/** Prioritized emergency contact response (API-SV05-010, US-02-004). */
public record EmergencyContactResponse(
        UUID id,
        String fullName,
        String relationship,
        String phone,
        String phoneMasked,
        String provinceCode,
        short priority,
        boolean hasHouseKey) {}
