package vn.homecare.caregiver.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record PartnerContractResponse(
        UUID id, int contractVersion, int hospitalShareBps, LocalDate effectiveFrom, LocalDate effectiveTo) {}
