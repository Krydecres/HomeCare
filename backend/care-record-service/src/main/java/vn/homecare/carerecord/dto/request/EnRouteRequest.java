package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-004: Báo 'Đang tới'. */
public record EnRouteRequest(@NotNull UUID shiftId, Double lat, Double lng) {}
