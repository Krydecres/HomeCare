package vn.homecare.customer.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Baseline health profile response; hides infectious disease name from caregivers if customer opted out (US-02-002). */
public record HealthProfileResponse(
        UUID id,
        UUID careRecipientId,
        String conditions,
        String allergies,
        String medications,
        String mobilityNotes,
        List<String> medicalDevices,
        List<String> riskFlags,
        boolean infectiousPpeRequired,
        boolean infectiousDiscloseName,
        String infectiousDetail,
        String familyWishes,
        List<String> dischargeDocumentKeys,
        int profileVersion,
        Instant updatedAt) {}
