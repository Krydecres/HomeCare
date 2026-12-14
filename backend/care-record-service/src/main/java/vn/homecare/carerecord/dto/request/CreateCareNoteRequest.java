package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-012: Ghi chú ca / bàn giao. */
public record CreateCareNoteRequest(
        @NotNull UUID visitId, @NotNull String content, boolean isHandover) {}
