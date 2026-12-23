package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreatePartnerContractRequest(
        @Min(0) @Max(10000) int hospitalShareBps, @NotNull LocalDate effectiveFrom, LocalDate effectiveTo) {}
