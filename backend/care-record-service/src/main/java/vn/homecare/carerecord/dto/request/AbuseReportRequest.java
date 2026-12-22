package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-017: Báo dấu hiệu bạo hành / bỏ bê. */
public record AbuseReportRequest(
        @NotNull UUID visitId, @NotNull String description, String evidenceKey) {}
