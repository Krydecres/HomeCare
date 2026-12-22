package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-007: Mã xác nhận 6 số cho người nhà. */
public record CheckInCodeRequest(@NotNull UUID shiftId) {}
