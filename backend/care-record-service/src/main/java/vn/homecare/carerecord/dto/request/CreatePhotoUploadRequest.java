package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-011: Lấy presigned URL chụp ảnh. */
public record CreatePhotoUploadRequest(
        @NotNull UUID visitId,
        @NotNull String photoKind,
        @NotNull UUID consentRef) {}
