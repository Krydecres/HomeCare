package vn.homecare.customer.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Detailed care recipient profile (API-SV05-004 → 006, US-02-001, 005, 011, US-14-005). */
public record CareRecipientResponse(
        UUID id,
        UUID ownerCustomerId,
        String fullName,
        LocalDate dateOfBirth,
        String gender,
        String relationship,
        String recipientType,
        String mobilityLevel,
        String cognitiveStatus,
        String dependencyLevel,
        boolean livesAlone,
        BigDecimal weightKg,
        Short heightCm,
        String preferredLanguage,
        String hobbies,
        String avatarKey,
        UUID elderAccountId,
        UUID motherRecipientId,
        Map<String, Object> newbornDetails,
        String bloodType,
        String preferredHospitalName,
        String preferredHospitalAddress,
        String bhytNumberMasked,
        boolean requiresTwoCaregiversWarning,
        boolean highDependencyAloneSuggestion,
        List<String> safetyProtocols,
        HealthProfileResponse healthProfile,
        List<CareAddressResponse> addresses,
        List<EmergencyContactResponse> emergencyContacts,
        Instant createdAt,
        Instant updatedAt) {}
