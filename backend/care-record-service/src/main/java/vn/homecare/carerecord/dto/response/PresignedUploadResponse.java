package vn.homecare.carerecord.dto.response;

/** API-SV10-011: Presigned URL upload ảnh. */
public record PresignedUploadResponse(String uploadUrl, String fileKey) {}
