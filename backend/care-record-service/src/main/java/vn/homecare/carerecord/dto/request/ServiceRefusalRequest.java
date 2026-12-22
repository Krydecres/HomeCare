package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-016: Khách từ chối dịch vụ. */
public record ServiceRefusalRequest(
        @NotNull UUID visitId, @NotNull String reason) {}
