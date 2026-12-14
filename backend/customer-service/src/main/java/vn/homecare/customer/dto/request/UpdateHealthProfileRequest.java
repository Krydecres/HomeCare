package vn.homecare.customer.dto.request;

import jakarta.validation.constraints.Size;
import java.util.List;

/** Update encrypted baseline health profile (API-SV05-007, US-02-002, US-02-004). */
public record UpdateHealthProfileRequest(
        @Size(max = 2000) String conditions,
        @Size(max = 2000) String allergies,
        @Size(max = 2000) String medications,
        @Size(max = 2000) String mobilityNotes,
        List<String> medicalDevices,
        List<String> riskFlags,
        Boolean infectiousPpeRequired,
        Boolean infectiousDiscloseName,
        @Size(max = 1000) String infectiousDetail,
        @Size(max = 1000) String familyWishes,
        List<String> dischargeDocumentKeys) {}
